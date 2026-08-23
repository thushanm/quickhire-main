# Stage 1: Build React App with Node 22
FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build

# Stage 2: Serve with Nginx on Port 8080
FROM nginx:alpine
COPY --from=build /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY docker-entrypoint.d/40-quickhire-config.sh /docker-entrypoint.d/40-quickhire-config.sh
RUN chmod +x /docker-entrypoint.d/40-quickhire-config.sh

EXPOSE 8080
ENV PORT=8080
ENV API_GATEWAY_URL=http://localhost:8080

CMD ["nginx", "-g", "daemon off;"]
