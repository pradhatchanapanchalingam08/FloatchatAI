# ---------- build ----------
FROM node:20-alpine AS build
WORKDIR /app
COPY package.json .npmrc ./
RUN npm install
COPY . .
ARG VITE_DEMO_MODE=false
ENV VITE_API_BASE_URL=/api VITE_DEMO_MODE=$VITE_DEMO_MODE
RUN npm run build

# ---------- serve ----------
FROM nginx:1.27-alpine
COPY --from=build /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
HEALTHCHECK --interval=20s --timeout=3s CMD wget -qO- http://localhost/ >/dev/null || exit 1
