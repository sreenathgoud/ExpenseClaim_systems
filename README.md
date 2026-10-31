# Expense Claim System

## CI/CD workflow

The GitHub Actions workflow at `.github/workflows/expense-claim-ci-cd.yml` verifies all six Spring Boot services, builds their Docker images, publishes images to Docker Hub, and deploys with Docker Compose over SSH.

| Event | Workflow |
|---|---|
| Push to `feature/**` | Maven verification and Docker build checks; no publish or deployment |
| Pull request to `development` or `main` | Maven verification and Docker build checks |
| Push to `development` | Verify, publish `development` and commit-SHA image tags, then deploy to the `development` GitHub Environment |
| Push to `main` | Verify, publish `production` and commit-SHA image tags, then deploy to the `production` GitHub Environment |

The workflow does not use Amazon ECR. Each service is published as `DOCKERHUB_USERNAME/expense-claim-SERVICE:TAG`. Both environments can run on the same EC2 instance: they use separate Compose projects and directories, with the DEV API gateway on port `8080` and the PROD gateway on port `8081`.

### GitHub configuration

Add these repository secrets:

- `DOCKERHUB_USERNAME`
- `DOCKERHUB_TOKEN` — a Docker Hub access token with permission to push the image repositories

Create GitHub Environments named `development` and `production`. Add the following secrets to each environment. `EC2_HOST`, `EC2_USER`, `EC2_SSH_PRIVATE_KEY`, and `EC2_KNOWN_HOSTS` can refer to the same EC2 instance in both environments. Use separate database credentials and database URLs for DEV and PROD.

- `EC2_HOST` — the environment's EC2 public DNS name or IP
- `EC2_USER` — the SSH user
- `EC2_SSH_PRIVATE_KEY` — a dedicated, non-interactive private key for that SSH user
- `EC2_KNOWN_HOSTS` — the verified host-key entry for the EC2 instance
- `DEPLOY_ENV_FILE` — multiline `.env` values used by `deployment/docker-compose.yml`

`DEPLOY_ENV_FILE` must define these values (use the corresponding environment's RDS endpoint and schemas):

```dotenv
DISCOVER_DB_URL=jdbc:mysql://<rds-endpoint>:3306/<environment>_discover_db
APIGATEWAY_DB_URL=jdbc:mysql://<rds-endpoint>:3306/<environment>_apigateway_db
USER_DB_URL=jdbc:mysql://<rds-endpoint>:3306/<environment>_user_db
EXPENSE_DB_URL=jdbc:mysql://<rds-endpoint>:3306/<environment>_expense_db
APPROVAL_DB_URL=jdbc:mysql://<rds-endpoint>:3306/<environment>_approval_db
REIMBURSEMENT_DB_URL=jdbc:mysql://<rds-endpoint>:3306/<environment>_reimbursement_db
RDS_DB_USERNAME=<database-user>
RDS_DB_PASSWORD=<database-password>
JWT_PRIVATE_KEY_HOST_PATH=/absolute/path/on/ec2/<environment>/private.pem
JWT_PUBLIC_KEY_HOST_PATH=/absolute/path/on/ec2/<environment>/public.pem
```

For `development`, replace `<environment>` with `dev`; for `production`, use `prod`. Connect to RDS in MySQL Workbench with an administrative account, open [create-databases.sql](./deployment/create-databases.sql), and execute it to create the 12 schemas. Create a separate MySQL user for each environment and grant it access only to that environment's six schemas.

Quote `.env` values containing characters interpreted by Compose, such as `$` or `#`. Provision separate DEV and PROD JWT key files on the EC2 instance before deploying. The private keys must be readable by the container's non-root user. The workflow deploys each environment into its own directory and Compose project, so deploying one does not replace the other.

Configure required reviewers on the `production` GitHub Environment if production deployments should require approval. Protect `development` and `main` with branch rules requiring pull requests if deployments must not be triggered by direct pushes.

### Connect to RDS from MySQL Workbench

Keep the RDS instance private and connect through the EC2 instance using Workbench's SSH tunnel:

1. In AWS, confirm the RDS instance is running, uses the MySQL engine, and note its endpoint and port (normally `3306`).
2. In the RDS security group's inbound rules, allow MySQL/TCP `3306` from the EC2 instance's security group. Do not open MySQL to `0.0.0.0/0`.
3. In the EC2 security group's inbound rules, allow SSH/TCP `22` from your current public IP with a `/32` mask. Use an SSH account and private key authorized on that instance.
4. In MySQL Workbench, create a connection and set **Connection Method** to **Standard TCP/IP over SSH**:
   - **SSH Hostname**: EC2 public DNS name or IP, followed by `:22`
   - **SSH Username**: your EC2 SSH account
   - **SSH Key File**: the matching private key file
   - **MySQL Hostname**: the RDS endpoint (hostname only, no `jdbc:mysql://` prefix)
   - **MySQL Server Port**: `3306` or the port shown for the RDS instance
   - **Username** and **Password**: a MySQL database account; store the password in Workbench's vault if desired
5. Select **Test Connection**. After connecting, choose the service database/schema in Workbench's schema navigator.

The deployment uses a separate schema per service and environment (12 total; see above). Create the schemas in RDS before deploying, and use their names in the corresponding `*_DB_URL` values. Prefer a separate database account for Workbench administration rather than sharing either application's runtime account. Protect the SSH private key and database password; never commit them to the repository.

### EC2 and network prerequisites

- Install Docker Engine and the Docker Compose plugin on the EC2 instance.
- Ensure `EC2_USER` can run Docker and Docker Compose without `sudo`.
- Allow inbound SSH from the GitHub Actions runner or an approved runner network, and allow inbound TCP ports `8080` (DEV) and `8081` (PROD) only from intended API clients.
- GitHub-hosted runner IP ranges can change. Do not open SSH to `0.0.0.0/0`; use a controlled runner network, a self-hosted runner, or replace SSH deployment with AWS Systems Manager.
- Configure the RDS security group to allow MySQL from the EC2 security group.
- Ensure EC2 can reach Docker Hub and RDS. Eureka and the other service ports remain on the internal Compose network.
- Verify the EC2 SSH host key out of band before saving its entry as `EC2_KNOWN_HOSTS`.