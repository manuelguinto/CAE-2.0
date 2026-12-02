FROM node:22-bookworm-slim
RUN npm install -g @google/gemini-cli@0.71.1 && mkdir -p /work /etc/gemini-cli/policies /home/node/.gemini && chown node:node /home/node/.gemini
COPY deny.toml /etc/gemini-cli/policies/deny.toml
COPY settings.json /home/node/.gemini/settings.json
COPY runner.cjs /opt/cae-gemini.cjs
USER node
WORKDIR /work
ENV HOME=/home/node
ENTRYPOINT ["node", "/opt/cae-gemini.cjs"]
