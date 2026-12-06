# Smart Factory Production and Equipment Monitoring System

## Quick Start (Full Stack: App + MySQL + Prometheus + Grafana)
```bash
docker compose up --build
```

- **Web App:** http://localhost:8080
  - Admin: `admin` / `admin123`
  - Supervisor: `supervisor` / `super123`
  - Maintenance: `maintenance` / `maint123`
- **Prometheus:** http://localhost:9090
- **Grafana:** http://localhost:3000 (`admin` / `admin123`)

## Minikube Deployment
```bash
minikube start --cpus=2 --memory=4096
eval $(minikube docker-env)
docker build -t yourdockerhubusername/smart-factory-monitoring:latest .
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/mysql.yaml
kubectl apply -f k8s/app.yaml
minikube service smart-factory-service -n smart-factory
```
