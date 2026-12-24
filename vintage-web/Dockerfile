FROM node:22-alpine AS b
WORKDIR /w
COPY . .
RUN npm install && npm run build
FROM nginx:1.27-alpine
COPY --from=b /w/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
