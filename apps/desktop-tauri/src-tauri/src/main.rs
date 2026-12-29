#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]
mod worker;
use reqwest::{Client, Method, Url};
use serde_json::{json, Value};
use std::sync::Mutex;
use tauri::{ipc::{Request, InvokeBody, Response}, State};

type Result<T> = std::result::Result<T, String>;

#[derive(Default)]
struct Session(Mutex<Option<Server>>);
#[derive(Clone)]
struct Server { url: Url, token: String, http: Client }

fn server(url: &str, token: String) -> Result<Server> {
    let mut url = Url::parse(url.trim()).map_err(|_| "Enter an HTTPS address")?;
    if url.scheme() != "https" || url.host_str().is_none() || !url.username().is_empty()
        || url.password().is_some() || url.query().is_some() || url.fragment().is_some()
        || url.port() == Some(0) || token.len() > 2048 || token.chars().any(char::is_control) {
        return Err("Invalid HTTPS address or token".into());
    }
    let path = format!("{}/", url.path().trim_end_matches('/'));
    url.set_path(&path);
    let http = Client::builder().https_only(true).redirect(reqwest::redirect::Policy::none())
        .timeout(std::time::Duration::from_secs(180)).build().map_err(|_| "Network unavailable")?;
    Ok(Server { url, token, http })
}
impl Server {
    async fn send(&self, method: Method, path: &str, body: Option<Value>,
        form: Option<reqwest::multipart::Form>, limit: usize) -> Result<Vec<u8>> {
        let mut request = self.http.request(method, self.url.join(path).map_err(|_| "Invalid endpoint")?);
        if !self.token.is_empty() { request = request.bearer_auth(&self.token); }
        if let Some(value) = body { request = request.json(&value); }
        if let Some(value) = form { request = request.multipart(value); }
        let mut res = request.send().await.map_err(|_| "Server unreachable. Check the address and connection.")?;
        if res.status() == 401 || res.status() == 403 { return Err("Authentication failed".into()); }
        if res.status() == 404 { return Err("Record unavailable or expired".into()); }
        if !res.status().is_success() { return Err(format!("Server returned {}",res.status().as_u16())); }
        let mut bytes = Vec::new();
        while let Some(chunk) = res.chunk().await.map_err(|_| "Transfer interrupted")? {
            if bytes.len() + chunk.len() > limit { return Err("Response exceeds size limit".into()); }
            bytes.extend_from_slice(&chunk);
        }
        Ok(bytes)
    }
    async fn json(&self, method: Method, path: &str, body: Option<Value>) -> Result<Value> {
        let bytes = self.send(method,path,body,None,8*1024*1024).await?;
        if bytes.is_empty() { return Ok(Value::Null); }
        serde_json::from_slice(&bytes).map_err(|_| "Incompatible response".into())
    }
}
fn active(session: &Session) -> Result<Server> {
    session.0.lock().map_err(|_| "Session unavailable")?.clone().ok_or("Connect to a server first".into())
}
#[tauri::command]
async fn connect(app: tauri::AppHandle, url: String, token: String, save: bool, session: State<'_, Session>) -> Result<String> {
    let target = server(&url, token)?;
    let health = target.json(Method::GET,"healthz",None).await?;
    if health["status"]!="ok" || health["db"]!="ok" { return Err("Server not ready".into()); }
    for resource in ["garments","looks"] {
        if !target.json(Method::GET,&format!("{resource}?limit=1"),None).await?.is_array() {
            return Err("Incompatible server".into());
        }
    }
    let address = target.url.to_string();
    if save {
        let entry = keyring::Entry::new(&app.config().identifier,&address).map_err(|_| "Credential store unavailable")?;
        if target.token.is_empty() {
            match entry.delete_credential() {
                Ok(()) | Err(keyring::Error::NoEntry) => (),
                Err(_) => return Err("Cannot clear previous credential".into()),
            }
        } else { entry.set_password(&target.token).map_err(|_| "Cannot save credential")?; }
        *session.0.lock().map_err(|_| "Session unavailable")? = Some(target);
    }
    Ok(address)
}
#[tauri::command]
fn resume(app: tauri::AppHandle, url: String, session: State<'_, Session>) -> Result<()> {
    let entry = keyring::Entry::new(&app.config().identifier,&url).map_err(|_| "Credential store unavailable")?;
    let token = match entry.get_password() {
        Ok(value) => value,
        Err(keyring::Error::NoEntry) => String::new(),
        Err(_) => return Err("Credential store unavailable".into()),
    };
    *session.0.lock().map_err(|_| "Session unavailable")? = Some(server(&url,token)?);
    Ok(())
}
#[tauri::command]
fn disconnect(session: State<'_, Session>) { if let Ok(mut value) = session.0.lock() { *value = None; } }
fn id(id: &str) -> Result<&str> {
    if id.is_empty() || id.len()>128 || !id.bytes().all(|c| c.is_ascii_alphanumeric() || c==b'-' || c==b'_') {
        return Err("Invalid record identifier".into());
    }
    Ok(id)
}
#[tauri::command]
async fn record(session: State<'_, Session>, action: String, key: String, payload: Option<Value>) -> Result<Value> {
    let s = active(&session)?;
    let (method,path) = match action.as_str() {
        "garments" | "looks" => {
            let mut rows = Vec::new();
            loop {
                let page = s.json(Method::GET,&format!("{action}?limit=200&offset={}",rows.len()),None).await?;
                let items = page.as_array().ok_or("Invalid catalogue")?;
                rows.extend_from_slice(items);
                if items.len()<200 { break; }
                if rows.len()>10000 { return Err("Catalogue too large".into()); }
            }
            return Ok(json!(rows));
        }
        "run" => (Method::GET,format!("runway/{}",id(&key)?)),
        "edit" => (Method::PATCH,format!("garments/{}",id(&key)?)),
        "repair" => (Method::PATCH,format!("looks/{}",id(&key)?)),
        "delete" => (Method::DELETE,format!("garments/{}",id(&key)?)),
        "deleteRun" => (Method::DELETE,format!("runway/{}",id(&key)?)),
        _ => return Err("Unsupported action".into())
    };
    if payload.as_ref().is_some_and(|v| v.to_string().len()>65536) { return Err("Request too large".into()); }
    s.json(method,&path,payload).await
}
#[tauri::command]
async fn media(session: State<'_, Session>, kind: String, key: String) -> Result<Response> {
    let s = active(&session)?;
    let path = match kind.as_str() {
        "texture"|"original" => format!("garments/{}/{kind}",id(&key)?),
        "video" => format!("runway/{}/video",id(&key)?),
        _ => return Err("Invalid media type".into())
    };
    let bytes = s.send(Method::GET,&path,None,None,(if kind=="video" {200} else {24}) *1024*1024).await?;
    Ok(Response::new(bytes))
}
#[tauri::command]
async fn upload(request: Request<'_>, session: State<'_, Session>) -> Result<Value> {
    let s = active(&session)?;
    let mode = request.headers().get("x-mode").and_then(|v|v.to_str().ok()).unwrap_or_default();
    let video = mode=="video";
    if !video && !matches!(mode,"flat"|"worn_upper"|"worn_lower"|"worn_full") { return Err("Invalid import mode".into()); }
    let InvokeBody::Raw(bytes) = request.body() else {return Err("Missing file".into())};
    if bytes.is_empty() || bytes.len() > (if video {200} else {20})*1024*1024 {return Err("Invalid file size".into());}
    let valid = if video { bytes.get(4..8)==Some(b"ftyp") } else {
        bytes.starts_with(b"\xff\xd8") || bytes.starts_with(b"\x89PNG") || bytes.get(8..12)==Some(b"WEBP")
    };
    if !valid {return Err("Unsupported media".into());}
    let part = reqwest::multipart::Part::bytes(bytes.clone()).file_name(if video {"walk.mp4"} else {"garment.jpg"});
    let mut form = reqwest::multipart::Form::new().part("file",part);
    if !video {form = form.text("mode",mode.to_owned());}
    let result = s.send(Method::POST,if video {"runway/analyze"} else {"garments"},None,Some(form),8*1024*1024).await?;
    serde_json::from_slice(&result).map_err(|_| "Invalid response".into())
}
fn main() {
    tauri::Builder::default()
        .manage(Session::default())
        .manage(worker::Supervisor::default())
        .invoke_handler(tauri::generate_handler![
            connect, resume, disconnect, record, media, upload, worker::local_worker
        ])
        .run(tauri::generate_context!()).expect("Failed to launch Fashyy");
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn rejects_unsafe_inputs() {
        for url in ["http://localhost", "https://user@host", "https://host?x", "https://host/#a"] {
            assert!(server(url, String::new()).is_err());
        }
        for key in ["../a", "a/b", "a?query", ""] { assert!(id(key).is_err()); }
    }
}
