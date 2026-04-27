FROM node:20-alpine AS deps
WORKDIR /app

COPY apps/enterprise-space/frontend/package.json apps/enterprise-space/frontend/package-lock.json ./
RUN npm ci

FROM node:20-alpine AS build
WORKDIR /app

ARG NEXT_PUBLIC_API_BASE_URL=/enterprise
ARG NEXT_BASE_PATH=/enterprise
ENV NEXT_PUBLIC_API_BASE_URL=${NEXT_PUBLIC_API_BASE_URL}
ENV NEXT_BASE_PATH=${NEXT_BASE_PATH}

COPY --from=deps /app/node_modules ./node_modules
COPY apps/enterprise-space/frontend .
RUN rm -rf .next && npm run build && rm -rf .next/cache

FROM node:20-alpine
WORKDIR /app

ARG NEXT_BASE_PATH=/enterprise
ENV NODE_ENV=production
ENV PORT=3000
ENV HOSTNAME=0.0.0.0
ENV NEXT_BASE_PATH=${NEXT_BASE_PATH}

COPY --from=build /app/package.json /app/package-lock.json ./
COPY --from=build /app/node_modules ./node_modules
COPY --from=build /app/.next ./.next
COPY --from=build /app/next.config.ts ./next.config.ts

EXPOSE 3000

CMD ["npm", "run", "start", "--", "--hostname", "0.0.0.0", "--port", "3000"]
