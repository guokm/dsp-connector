FROM node:22-alpine AS deps
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci

FROM node:22-alpine AS builder
WORKDIR /app
ENV NEXT_TELEMETRY_DISABLED=1
ARG NEXT_PUBLIC_API_BASE_URL=/market-portal
ARG NEXT_PUBLIC_MARKET_TOKEN=
ARG NEXT_BASE_PATH=/market-portal
ENV NEXT_PUBLIC_API_BASE_URL=${NEXT_PUBLIC_API_BASE_URL}
ENV NEXT_PUBLIC_MARKET_TOKEN=${NEXT_PUBLIC_MARKET_TOKEN}
ENV NEXT_BASE_PATH=${NEXT_BASE_PATH}
COPY --from=deps /app/node_modules ./node_modules
COPY . .
RUN rm -rf .next && npm run build && rm -rf .next/cache

FROM node:22-alpine AS runner
WORKDIR /app

ARG NEXT_BASE_PATH=/market-portal
ENV NODE_ENV=production
ENV NEXT_TELEMETRY_DISABLED=1
ENV PORT=3002
ENV NEXT_BASE_PATH=${NEXT_BASE_PATH}

COPY --from=builder /app/.next/standalone ./
COPY --from=builder /app/.next/static ./.next/static
COPY --from=builder /app/public ./public

EXPOSE 3002
CMD ["node", "server.js"]
