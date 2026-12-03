FROM python:3.12-slim
WORKDIR /app
COPY job-search-service/requirements.txt .
RUN pip install --no-cache-dir --index-url https://download.pytorch.org/whl/cpu 'torch==2.15.0' && pip install --no-cache-dir -r requirements.txt
COPY job-search-service/app ./app
COPY job-search-service/static ./static
