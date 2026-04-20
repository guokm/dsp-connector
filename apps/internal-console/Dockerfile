# Step 1: 编译层
FROM node:20-alpine AS build
WORKDIR /app
COPY package.json ./
# 如果有 package-lock 可以加上 COPY package-lock.json ./
RUN npm install
COPY . .
RUN npm run build

# Step 2: Nginx 静态托管
FROM nginx:alpine
# 将 Vite build 出来的 dist 放入 nginx
COPY --from=build /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
