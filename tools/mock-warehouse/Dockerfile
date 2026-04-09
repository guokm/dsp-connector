FROM python:3.12-alpine
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY server.py .
ENV MOCK_WAREHOUSE_PORT=8090
ENV MOCK_WAREHOUSE_WORKERS=1
ENV MOCK_WAREHOUSE_THREADS=4
EXPOSE 8090
HEALTHCHECK --interval=10s --timeout=5s --retries=6 \
  CMD wget -qO- http://127.0.0.1:8090/health || exit 1
CMD ["sh", "-c", "gunicorn --bind 0.0.0.0:${MOCK_WAREHOUSE_PORT} --workers ${MOCK_WAREHOUSE_WORKERS} --threads ${MOCK_WAREHOUSE_THREADS} --access-logfile - --error-logfile - server:app"]
