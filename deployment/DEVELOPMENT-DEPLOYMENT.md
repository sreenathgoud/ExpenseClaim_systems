# Development Deployment

Pushes to `integration/**` run verification only. After the changes are merged
into `development`, the CI/CD workflow verifies the project, publishes the
affected Docker images to Docker Hub, and deploys the development stack to the
EC2-hosted self-hosted runner. Configure the `development` GitHub Environment
and deployment prerequisites described in the repository README first.
