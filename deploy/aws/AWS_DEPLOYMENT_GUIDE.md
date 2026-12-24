# AWS Production Deployment Guide — Krikbuzz Live

This guide deploys **Krikbuzz Live** on AWS with persistent MySQL (Amazon RDS), HTTPS/WSS termination, continuous server-side simulation, and availability through **31 January 2027**.

> [!IMPORTANT]
> Per project rules, no paid AWS resources are provisioned automatically without your explicit approval. Review the service list and estimated monthly cost below before running provisioning commands.

---

## Recommended AWS Architecture & Estimated Cost

1. **Compute**: 1x Amazon EC2 `t3.small` (2 vCPU, 2 GB RAM, Ubuntu 24.04 LTS, Elastic IP) — runs Docker Compose (`backend` Spring Boot + `frontend` Nginx reverse proxy).
   - Estimated cost: ~\$15–\$17/month (or Free Tier eligible `t2.micro`/`t3.micro` with 1 GB swap if within free tier).
2. **Persistent Database**: Amazon RDS for MySQL 8.0 (`db.t4g.micro`, 20 GB gp3 storage, `utf8mb4`, private VPC subnet accessible from EC2 security group on port `3306`).
   - Estimated cost: ~\$13–\$16/month (or Free Tier eligible for 12 months on new AWS accounts).
3. **DNS & HTTPS TLS**: Route 53 (or existing domain) + Let's Encrypt (`certbot`) for automatic HTTPS (`https://`) and Secure WebSockets (`wss://`).
4. **Monitoring & Logs**: Docker `json-file` log rotation + CloudWatch Agent / `/api/health` uptime alarm.

---

## Step-by-Step Deployment

### Step 1: Provision RDS MySQL (`krikbuzz_live`)
1. Create an RDS MySQL 8.0 instance with database name `krikbuzz_live` (`utf8mb4_unicode_ci`).
2. Restrict RDS Security Group inbound `3306` strictly to the EC2 Security Group.

### Step 2: Provision EC2 Instance
1. Launch Ubuntu 24.04 EC2 instance with Elastic IP.
2. Security Group inbound rules: `22` (your IP), `80` (HTTP redirect + Certbot), `443` (HTTPS & WSS).
3. Install Docker & Docker Compose plugin on EC2:
   ```bash
   sudo apt-get update && sudo apt-get install -y docker.io docker-compose-v2 certbot
   sudo usermod -aG docker $USER
   ```

### Step 3: Issue TLS Certificate (HTTPS + WSS)
```bash
sudo certbot certonly --standalone -d krikbuzz.yourdomain.com
```
Update `server_name` and certificate paths in `deploy/aws/nginx-tls.conf`.

### Step 4: Configure Secrets & Launch
```bash
git clone https://github.com/<your-user>/krikbuzz-live.git
cd krikbuzz-live/deploy/aws
cp .env.prod.example .env.prod
nano .env.prod   # Set RDS DB_URL, DB_PASSWORD, JWT_SECRET, ADMIN_SEED_PASSWORD, GEMINI_API_KEY
docker compose -f docker-compose.prod.yml up -d --build
```

### Step 5: Live Verification Checklist
- `curl -f https://krikbuzz.yourdomain.com/api/health` -> `{"status":"ok"}`
- `curl -f https://krikbuzz.yourdomain.com/api/matches` -> confirms RDS seed & live `demo` match
- Open `https://krikbuzz.yourdomain.com/live` -> verify WebSocket connects over `wss://` and updates every 3 seconds independently of browser sessions
- Verify `/api/matches/demo/balls?since=0` and `/ws?matchId=demo&since=0` sequence recovery
