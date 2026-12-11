FROM node:22-alpine
WORKDIR /app
COPY package.json ./
COPY src ./src
ENV PORT=8080
ENV DB_PATH=/app/data/finsnap.db
EXPOSE 8080
CMD ["node", "src/server.js"]
