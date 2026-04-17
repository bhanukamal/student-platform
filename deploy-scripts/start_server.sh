#!/bin/bash
cat << 'EOF' > /etc/systemd/system/student-platform.service
[Unit]
Description=Student Platform Backend
After=network.target

[Service]
User=root
# We expect RDS details to be injected via parameters, but for simplicity, we pass via standard config or assume IAM role allows grabbing secrets
Environment="SPRING_PROFILES_ACTIVE=prod"
ExecStart=/usr/bin/java -jar /opt/student-platform/application.jar
SuccessExitStatus=143
Restart=always
RestartSec=5

[Install]
WantedBy=multi-user.target
EOF

systemctl daemon-reload
systemctl enable student-platform
systemctl start student-platform
