FROM python:3.13-slim

# ffmpeg for the analyzer, libegl1 and libgl1 because mediapipe loads them even
# for CPU inference.
RUN apt-get update \
 && apt-get install -y --no-install-recommends ffmpeg libegl1 libgl1 libglib2.0-0 \
 && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY backend/requirements.txt ./
RUN pip install --no-cache-dir -r requirements.txt

COPY backend/ ./

ENV WARDROBE_DATA_DIR=/data \
    U2NET_HOME=/models \
    WARDROBE_MODEL_CACHE=/models \
    PYTHONUNBUFFERED=1

EXPOSE 8000
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
