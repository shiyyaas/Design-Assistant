//! Supervises the loopback worker that gives Local mode real processing.
//!
//! The worker is started once per app launch, hands back its port and token on
//! stdout, and is killed when the app closes. If it cannot be started the
//! frontend falls back to manual entry instead of failing.

use serde_json::{json, Value};
use std::io::{BufRead, BufReader};
use std::path::PathBuf;
use std::process::{Child, Command, Stdio};
use std::sync::{mpsc, Mutex};
use std::time::Duration;
use tauri::Manager;

const HANDSHAKE_TIMEOUT: Duration = Duration::from_secs(120);

pub struct Worker {
    url: String,
    token: String,
    child: Child,
}

impl Drop for Worker {
    fn drop(&mut self) {
        let _ = self.child.kill();
        let _ = self.child.wait();
    }
}

#[derive(Default)]
pub struct Supervisor(Mutex<Option<Worker>>);

struct Launch {
    program: PathBuf,
    args: Vec<String>,
    cwd: Option<PathBuf>,
}

fn bundled(dir: &std::path::Path) -> Option<Launch> {
    let root = dir.join("worker");
    let exe = root.join(if cfg!(windows) { "fashyy-worker.exe" } else { "fashyy-worker" });
    if exe.is_file() {
        return Some(Launch { program: exe, args: Vec::new(), cwd: Some(root) });
    }
    let python = root.join(if cfg!(windows) { "python.exe" } else { "python3" });
    if python.is_file() {
        return Some(Launch {
            program: python,
            args: vec!["-m".into(), "app.worker".into()],
            cwd: Some(root),
        });
    }
    None
}

fn launch(app: &tauri::AppHandle) -> Result<Launch, String> {
    if let Ok(program) = std::env::var("FASHYY_WORKER_EXE") {
        return Ok(Launch { program: program.into(), args: Vec::new(), cwd: None });
    }
    if let Ok(dir) = app.path().resource_dir() {
        if let Some(found) = bundled(&dir) {
            return Ok(found);
        }
    }
    if !cfg!(debug_assertions) {
        return Err("The local worker is not installed with this build.".into());
    }
    let python = std::env::var("FASHYY_WORKER_PYTHON").unwrap_or_else(|_| "python".into());
    let backend = PathBuf::from(env!("CARGO_MANIFEST_DIR")).join("../../backend");
    Ok(Launch {
        program: python.into(),
        args: vec!["-m".into(), "app.worker".into()],
        cwd: Some(backend),
    })
}

fn handshake(line: &str) -> Option<(String, String)> {
    let value: Value = serde_json::from_str(line.trim()).ok()?;
    if value["event"] != "ready" {
        return None;
    }
    let host = value["host"].as_str()?;
    let port = value["port"].as_u64()?;
    let token = value["token"].as_str()?;
    Some((format!("http://{host}:{port}"), token.to_owned()))
}

fn start(app: &tauri::AppHandle) -> Result<Worker, String> {
    let launch = launch(app)?;
    let mut command = Command::new(&launch.program);
    command
        .args(&launch.args)
        .arg("--parent-pid")
        .arg(std::process::id().to_string())
        .stdin(Stdio::null())
        .stdout(Stdio::piped())
        .stderr(Stdio::null());
    if let Some(cwd) = launch.cwd {
        command.current_dir(cwd);
    }
    #[cfg(windows)]
    {
        use std::os::windows::process::CommandExt;
        const CREATE_NO_WINDOW: u32 = 0x0800_0000;
        command.creation_flags(CREATE_NO_WINDOW);
    }
    let mut child = command
        .spawn()
        .map_err(|_| "The local worker could not be started.".to_string())?;
    let stdout = child
        .stdout
        .take()
        .ok_or("The local worker produced no output.")?;
    let (tx, rx) = mpsc::channel();
    // Keep draining stdout so the worker never blocks on a closed pipe.
    std::thread::spawn(move || {
        let mut sent = false;
        for line in BufReader::new(stdout).lines().map_while(std::result::Result::ok) {
            if sent {
                continue;
            }
            if let Some((url, token)) = handshake(&line) {
                sent = true;
                let _ = tx.send((url, token));
            }
        }
    });
    match rx.recv_timeout(HANDSHAKE_TIMEOUT) {
        Ok((url, token)) => Ok(Worker { url, token, child }),
        Err(_) => {
            let _ = child.kill();
            let _ = child.wait();
            Err("The local worker did not become ready.".into())
        }
    }
}

#[tauri::command]
pub async fn local_worker(
    app: tauri::AppHandle,
    supervisor: tauri::State<'_, Supervisor>,
) -> Result<Option<Value>, String> {
    {
        let mut guard = supervisor.0.lock().map_err(|_| "Worker unavailable")?;
        if let Some(worker) = guard.as_mut() {
            match worker.child.try_wait() {
                Ok(None) => {
                    return Ok(Some(json!({ "url": worker.url, "token": worker.token })));
                }
                _ => *guard = None,
            }
        }
    }
    let clone = app.clone();
    let started = tauri::async_runtime::spawn_blocking(move || start(&clone))
        .await
        .map_err(|_| "Worker unavailable".to_string())?;
    match started {
        Ok(worker) => {
            let value = json!({ "url": worker.url, "token": worker.token });
            *supervisor.0.lock().map_err(|_| "Worker unavailable")? = Some(worker);
            Ok(Some(value))
        }
        Err(reason) => {
            eprintln!("local worker unavailable: {reason}");
            Ok(None)
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn accepts_the_ready_handshake_only() {
        let line = r#"{"event": "ready", "host": "127.0.0.1", "port": 51234, "token": "abc"}"#;
        assert_eq!(
            handshake(line),
            Some(("http://127.0.0.1:51234".to_string(), "abc".to_string()))
        );
        assert_eq!(handshake(r#"{"event": "started", "port": 1}"#), None);
        assert_eq!(handshake("Downloading models"), None);
        assert_eq!(handshake(r#"{"event": "ready"}"#), None);
    }
}
