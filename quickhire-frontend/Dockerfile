# Stage 1: Build React App with Node 22
FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm install
COPY . .
RUN npm run build

# Stage 2: Serve with Nginx on Port 8080
FROM nginx:alpine
COPY --from=build /app/dist /usr/share/nginx/html

# Cloud Run default port 8080 config with React router fallback
RUN echo 'server { listen 8080; location / { root /usr/share/nginx/html; index index.html index.htm; try_files $uri $uri/ /index.html; } }' > /etc/nginx/conf.d/default.conf

EXPOSE 8080
ENV PORT=8080

CMD ["nginx", "-g", "daemon off;"]