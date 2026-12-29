# Angular UI

Start the Spring Boot backend from the project root with `(cd backend && ./mvnw spring-boot:run)`, then run these commands from `frontend/`:

```bash
npm install
npm start
```

Open `http://127.0.0.1:4200`. The development server proxies `/api` requests to the backend at `http://127.0.0.1:8080`.

Create a production build with `npm run build` or run the UI tests with `npm test`.
