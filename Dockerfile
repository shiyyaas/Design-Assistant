FROM python:3.13-slim

# ffmpeg for the analyzer. mediapipe dlopens the EGL/GL stack even when it runs
# on the CPU, and it needs all three: without libgles2 the pose landmarker dies
# with "libGLESv2.so.2: cannot open shared object file".
RUN apt-get update \
 && apt-get install -y --no-install-recommends ffmpeg libegl1 libgl1 libgles2 libglib2.0-0 \
 && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY backend/requirements.txt ./
RUN pip install --no-cache-dir -r requirements.txt

COPY backend/ ./

ENV WARDROBE_DATA_DIR=/data \
    U2NET_HOME=/models \
    WARDROBE_MODEL_CACHE=/models \
    PYTHONUNBUFFERED=1

# Spaces runs Docker containers as an unprivileged user, so the writable
# directories must exist and be writable before the app starts.
RUN mkdir -p /data /models && chmod 777 /data /models

EXPOSE 8000
# Render, Railway and Fly all inject the port they expect the app to bind to.
CMD ["sh", "-c", "uvicorn app.main:app --host 0.0.0.0 --port ${PORT:-8000}"]
