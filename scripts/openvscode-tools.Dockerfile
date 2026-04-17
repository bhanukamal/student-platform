FROM node:20-bullseye AS node_runtime

FROM gitpod/openvscode-server:latest

USER root

# Copy Node.js + npm from the official Node image (no apt network required).
COPY --from=node_runtime /usr/local/bin/node /usr/local/bin/node
COPY --from=node_runtime /usr/local/lib/node_modules /usr/local/lib/node_modules

RUN ln -sf /usr/local/lib/node_modules/npm/bin/npm-cli.js /usr/local/bin/npm \
	&& ln -sf /usr/local/lib/node_modules/npm/bin/npx-cli.js /usr/local/bin/npx

USER openvscode-server
