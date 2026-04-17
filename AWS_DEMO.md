# AWS 5-Service Demo (Including CI/CD Deployment)

This project has been updated to use 5 AWS services, proving a full-stack automated deployment pipeline on AWS infrastructure.

## Architecture Overview

We utilize the following **5 AWS Services**:

1. **Amazon S3**: Static web hosting for the React + Vite frontend. It serves compiled assets.
2. **Amazon RDS (MySQL)**: Managed SQL database for backend data. The Spring Boot backend connects to RDS using JDBC URLs and credentials provided by AWS. Example connection string:
   ```
   spring.datasource.url=jdbc:mysql://<rds-endpoint>:3306/<dbname>
   spring.datasource.username=<dbuser>
   spring.datasource.password=<dbpassword>
   ```
   In production, use AWS Secrets Manager or Parameter Store to manage credentials securely.
3. **Amazon EC2**: Virtual machine running Amazon Linux 2023, hosting the Spring Boot Java backend (.jar) behind a Security Group. The backend is configured to connect to the RDS instance using environment variables or secrets for the database endpoint, username, and password.
4. **AWS CodeBuild**: A fully managed build service that compiles the source code, runs tests, and produces software packages (both the frontend dist and backend jar).
5. **AWS CodePipeline**: A continuous delivery service that automates our release pipelines for fast and reliable application and infrastructure updates. It deploys the frontend to S3 and triggers AWS CodeDeploy to orchestrate the backend update on EC2.


## Architecture Diagram

```mermaid
graph TD
   A[User] -->|HTTP| B[S3: Frontend Hosting]
   A -->|HTTP| C[EC2: Spring Boot Backend]
   C -->|JDBC| D[RDS: MySQL Database]
   C -->|API| E[Lambda: Serverless Functions]
   E -->|DB/Storage| D
```



## CI/CD Pipeline Flow

1. **Source**: Code is pulled (e.g. from GitHub or CodeCommit).
2. **Build (CodeBuild)**:
   - Uses `buildspec.yml`.
   - Node.js environment executes `npm run build` for the frontend.
   - Java Corretto environment executes `mvn clean package` for the backend.
   - Generates two artifacts: `FrontendArtifact` and `BackendArtifact`.
3. **Deploy (CodePipeline + CodeDeploy)**:
   - S3 Deploy Provider copies `FrontendArtifact` mapping `dist/*` straight to the S3 bucket.
   - CodeDeploy Provider takes the `BackendArtifact` alongside the `appspec.yml` and pushes it to the EC2 instance.
   - `appspec.yml` stops the backend systemd service (`scripts/stop_server.sh`), replaces the `.jar` file, and starts the service again (`scripts/start_server.sh`).
   - The backend EC2 instance is configured to connect to the RDS SQL database using environment variables or AWS Secrets Manager.

## Deploying Your Infrastructure

We use HashiCorp Terraform to provision this infrastructure.

1. Ensure you have the `aws` CLI configured with credentials:
   ```bash
   aws configure
   ```
2. Change into the generic Infrastructure as Code (`iac`) directory:
   ```bash
   cd iac
   ```
3. Initialize and apply:
   ```bash
   terraform init
   terraform apply
   ```


*Note: For the pipeline to be fully functional with GitHub, you will need to add your GitHub connection ARN or token within the AWS console for CodePipeline.*
