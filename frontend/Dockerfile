# ============================================================================
# Stage 1: Build React 18 Application with Node
# ============================================================================
FROM node:20-alpine AS builder
WORKDIR /workspace

# Install dependencies with lockfile
COPY package*.json ./
RUN npm install

# Build static assets
COPY . .
RUN npm run build

# ============================================================================
# Stage 2: Serve with Hardened Nginx
# ============================================================================
FROM nginx:1.27-alpine AS runner

# Remove default nginx static assets
RUN rm -rf /usr/share/nginx/html/*

# Copy build artifacts and custom nginx configuration
COPY --from=builder /workspace/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80

HEALTHCHECK --interval=15s --timeout=5s --start-period=10s --retries=3 \
  CMD wget -q --spider http://localhost/ || exit 1

CMD ["nginx", "-g", "daemon off;"]

