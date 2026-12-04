FROM node:20-alpine
WORKDIR /seed
COPY package.json ./
RUN npm install --omit=dev --no-audit --no-fund
COPY seed.mjs ./
COPY fotos ./fotos
ENTRYPOINT ["node", "seed.mjs"]
CMD ["cargar"]
