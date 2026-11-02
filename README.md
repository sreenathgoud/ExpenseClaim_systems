# Expense Claim System

## Expense approval and reimbursement workflow

1. In **Departments**, an administrator creates each department needed by the organization.
2. The administrator creates an account from **Create Employee**, selects a department, and chooses `EMPLOYEE`, `MANAGER`, or `FINANCE_EXECUTIVE`. `ADMIN` cannot be assigned from this form.
3. In **Departments**, the administrator assigns an active manager in that same department.
4. An employee submits a claim with expense items and at least one receipt. A manager reviews it and approves or rejects it.
5. An approved claim creates a pending reimbursement for Finance. A Finance Executive verifies or rejects the reimbursement and can record the payment outcome.
6. Employees can see the manager decision, finance status, approved amount, and payment status in **My Claims**.

Every signed-in role can open **Change password** from the app-wide account link. The user must provide their current password and confirm a new password of at least eight characters.

Manager claim lists and individual claim access are limited to employees in the manager's assigned department. Reimbursement endpoints require a signed JWT and enforce role access; employee reimbursement lookup is checked against the employee ID stored on the reimbursement. Older reimbursement rows without an owner are checked against the employee's claim and assigned to that employee on the first authorized lookup. Sign in again after deployment so the token includes the current employee and manager-department claims.

Payment transactions are records entered by Finance; the application does not connect to a bank or transfer money. A real payout integration requires a separately selected payment provider and its secure configuration.

## CI/CD workflow

The GitHub Actions workflow at `.github/workflows/expense-claim-ci-cd.yml` verifies all six Spring Boot services and the Angular frontend, builds their Docker images, publishes images to Docker Hub, and deploys with Docker Compose on a self-hosted Linux x64 runner installed on EC2.

| Event | Workflow |
|---|---|
| Push to `feature/**` or `integration/**` | Maven/frontend verification and Docker build checks; no publish or deployment |
| Pull request to `integration/**`, `development`, or `main` | Maven/frontend verification and Docker build checks |
| Push to `development` | Verify, publish `development` and commit-SHA image tags, then deploy to the `development` GitHub Environment |
| Push to `main` | Verify, publish `production` and commit-SHA image tags, then deploy to the `production` GitHub Environment |

The workflow does not use Amazon ECR. Each service is published as `DOCKERHUB_USERNAME/expense-claim-SERVICE:TAG`; the frontend image is `DOCKERHUB_USERNAME/expense-claim-frontend:TAG`. Both environments can run on the same EC2 instance: they use separate Compose projects and directories, with the DEV frontend on port `80` and API gateway on port `8080`, and the PROD frontend on port `8082` and gateway on port `8081`.

### GitHub configuration

Add these repository secrets:

- `DOCKERHUB_USERNAME`
- `DOCKERHUB_TOKEN` — a Docker Hub access token with permission to push the image repositories

Create GitHub Environments named `development` and `production`. Add `DEPLOY_ENV_FILE` to each environment. The workflow runs directly on a self-hosted Linux x64 runner on EC2; it does not SSH to EC2, so no EC2 host or SSH credentials are needed in GitHub. Use separate database credentials and database URLs for DEV and PROD.

- `DEPLOY_ENV_FILE` — multiline `.env` values used by `deployment/docker-compose.yml`

`DEPLOY_ENV_FILE` must define these values. The SQL script creates separate development and production schemas for the four services that persist application data; Eureka and the gateway do not need databases.

```dotenv
USER_DB_URL=jdbc:mysql://<rds-endpoint>:3306/dev_user_db
EXPENSE_DB_URL=jdbc:mysql://<rds-endpoint>:3306/dev_expense_db
APPROVAL_DB_URL=jdbc:mysql://<rds-endpoint>:3306/dev_approval_db
REIMBURSEMENT_DB_URL=jdbc:mysql://<rds-endpoint>:3306/dev_reimbursement_db
RDS_DB_USERNAME=<database-user>
RDS_DB_PASSWORD=<database-password>
JWT_PRIVATE_KEY_HOST_PATH=/absolute/path/on/ec2/<environment>/private.pem
JWT_PUBLIC_KEY_HOST_PATH=/absolute/path/on/ec2/<environment>/public.pem
JWT_KEY_GROUP_ID=<numeric-ec2-group-id>
```

For the `production` environment, use the four corresponding `prod_*_db` names. Connect to RDS in MySQL Workbench with an administrative account, open [create-databases.sql](./deployment/create-databases.sql), and execute it to create all eight schemas. Create a separate MySQL user for each environment and grant it access only to that environment's four schemas. Create the databases before the first deployment; Hibernate creates/updates tables inside them.

Quote `.env` values containing characters interpreted by Compose, such as `$` or `#`. Provision separate DEV and PROD JWT key files on the EC2 instance before deploying. Keep the private key restricted: create a host group for the key readers, set the private key's group to that group with mode `640`, set the public key to a readable mode such as `644`, and set `JWT_KEY_GROUP_ID` to the host group's numeric ID. Compose adds that group to the user-service container so its non-root process can read the private key. Eureka clients receive the discovery URL as an explicit JVM system property to avoid using `localhost` inside containers. The workflow deploys each environment into its own directory and Compose project, so deploying one does not replace the other.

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

The deployment uses a separate schema per data-owning service and environment (eight total; see above). Create the schemas in RDS before deploying, and use their names in the corresponding `*_DB_URL` values. Prefer a separate database account for Workbench administration rather than sharing either application's runtime account. Protect the SSH private key and database password; never commit them to the repository.

### EC2 and network prerequisites

- Install Docker Engine and the Docker Compose plugin on the EC2 instance.
- Register the EC2-hosted runner with the labels `self-hosted`, `Linux`, and `X64`. Ensure its runner account can run Docker and Docker Compose without `sudo`.
- Allow inbound TCP ports `80` (DEV frontend), `8082` (PROD frontend), `8080` (DEV API gateway), and `8081` (PROD API gateway) only from intended clients. The workflow itself does not require inbound SSH; restrict SSH separately for administration.
- Configure the RDS security group to allow MySQL from the EC2 security group.
- Ensure EC2 can reach Docker Hub and RDS. Eureka and the other service ports remain on the internal Compose network.
- After deployment, the workflow waits for the containers and checks the frontend plus gateway routes to Expense, User, Approval, and Reimbursement. The Expense and Reimbursement checks also verify their RDS-backed APIs; a failed check causes a rollback to the previous image tags.