terraform {
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.0"
    }
  }
}

provider "aws" {
  region = var.aws_region
}

variable "aws_region" {
  default     = "us-east-1"
  description = "AWS region for all resources"
}

# ==========================================
# 1. Amazon S3 (Frontend Hosting)
# ==========================================
resource "aws_s3_bucket" "frontend_bucket" {
  bucket = "student-platform-frontend-${random_string.suffix.result}"
}

resource "aws_s3_bucket_website_configuration" "frontend_website" {
  bucket = aws_s3_bucket.frontend_bucket.id
  index_document {
    suffix = "index.html"
  }
  error_document {
    key = "index.html"
  }
}

resource "aws_s3_bucket_public_access_block" "frontend_bucket_pab" {
  bucket = aws_s3_bucket.frontend_bucket.id
  block_public_acls       = false
  block_public_policy     = false
  ignore_public_acls      = false
  restrict_public_buckets = false
}

resource "aws_s3_bucket_policy" "frontend_bucket_policy" {
  bucket = aws_s3_bucket.frontend_bucket.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect    = "Allow"
        Principal = "*"
        Action    = "s3:GetObject"
        Resource  = "${aws_s3_bucket.frontend_bucket.arn}/*"
      }
    ]
  })
  depends_on = [aws_s3_bucket_public_access_block.frontend_bucket_pab]
}

# ==========================================
# 2. Amazon RDS (Database)
# ==========================================
resource "aws_db_instance" "backend_db" {
  allocated_storage      = 20
  db_name                = "studentplatform"
  engine                 = "mysql"
  engine_version         = "8.0"
  instance_class         = "db.t3.micro"
  username               = "admin"
  password               = "securepassword123!" # In reality, use Secrets Manager!
  parameter_group_name   = "default.mysql8.0"
  skip_final_snapshot    = true
  publicly_accessible    = false
  vpc_security_group_ids = [aws_security_group.db_sg.id]
}

# ==========================================
# 3. Amazon EC2 (Backend Server)
# ==========================================
data "aws_ami" "amazon_linux_2023" {
  most_recent = true
  owners      = ["amazon"]
  filter {
    name   = "name"
    values = ["al2023-ami-2023.*-x86_64"]
  }
}

resource "aws_instance" "backend_server" {
  ami           = data.aws_ami.amazon_linux_2023.id
  instance_type = "t3.micro"
  
  vpc_security_group_ids = [aws_security_group.backend_sg.id]
  iam_instance_profile   = aws_iam_instance_profile.ec2_codedeploy_profile.name

  user_data = <<-EOF
              #!/bin/bash
              yum update -y
              yum install -y java-21-amazon-corretto-headless ruby wget rsync
              wget https://aws-codedeploy-us-east-1.s3.us-east-1.amazonaws.com/latest/install
              chmod +x ./install
              ./install auto
              systemctl enable codedeploy-agent
              systemctl start codedeploy-agent
              EOF

  tags = {
    Name = "StudentPlatformBackend"
  }
}

# ==========================================
# Security Groups
# ==========================================
resource "aws_security_group" "backend_sg" {
  name        = "backend_sg"
  description = "Allow HTTP and SSH inbound traffic"
  ingress {
    from_port   = 8080
    to_port     = 8080
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }
  ingress {
    from_port   = 22
    to_port     = 22
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"] # For demo purposes
  }
  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }
}

resource "aws_security_group" "db_sg" {
  name        = "db_sg"
  description = "Allow MySQL inbound traffic from backend"
  ingress {
    from_port       = 3306
    to_port         = 3306
    protocol        = "tcp"
    security_groups = [aws_security_group.backend_sg.id]
  }
}

# ==========================================
# IAM Roles for CodeDeploy / CodeBuild
# ==========================================
resource "aws_iam_role" "ec2_codedeploy_role" {
  name = "EC2CodeDeployRole"
  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{ Action = "sts:AssumeRole", Principal = { Service = "ec2.amazonaws.com" }, Effect = "Allow" }]
  })
}

resource "aws_iam_role_policy_attachment" "ec2_s3_readonly" {
  role       = aws_iam_role.ec2_codedeploy_role.name
  policy_arn = "arn:aws:iam::aws:policy/AmazonS3ReadOnlyAccess"
}

resource "aws_iam_instance_profile" "ec2_codedeploy_profile" {
  name = "EC2CodeDeployProfile"
  role = aws_iam_role.ec2_codedeploy_role.name
}

resource "random_string" "suffix" {
  length  = 6
  special = false
  upper   = false
}

# ==========================================
# 4. AWS CodeBuild & 5. AWS CodePipeline
# ==========================================
# (These sections setup the CI/CD deployment logic)
# In a real environment, CodePipeline hooks up via GitHub Source provider
# and initiates CodeBuild, which then pushes artifacts to S3 and CodeDeploy.

resource "aws_s3_bucket" "codepipeline_bucket" {
  bucket = "student-platform-pipeline-${random_string.suffix.result}"
}

# Note: Full IAM roles and resource attachments for CodePipeline/CodeBuild 
# are extensive. This infrastructure stub reflects how they are connected
# to deploy to the Frontend S3 bucket and Backend EC2 instance.
