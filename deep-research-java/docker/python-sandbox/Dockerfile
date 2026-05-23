FROM python:3.11-slim

RUN pip install --no-cache-dir \
    pandas==2.2.* \
    numpy==1.26.* \
    matplotlib==3.8.* \
    seaborn==0.13.*

RUN apt-get update && apt-get install -y --no-install-recommends \
    fonts-wqy-zenhei fonts-wqy-microhei \
    && rm -rf /var/lib/apt/lists/*

# Non-root user
RUN useradd -m sandbox
USER sandbox
WORKDIR /workspace

ENTRYPOINT ["python"]
