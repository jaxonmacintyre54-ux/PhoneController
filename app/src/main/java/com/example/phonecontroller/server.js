const http = require("http");

const PORT = process.env.PORT || 3000;

const server = http.createServer((req, res) => {
  res.writeHead(200, { "Content-Type": "application/json" });
  res.end(JSON.stringify({
    status: "online",
    app: "PhoneController"
  }));
});

server.listen(PORT, "0.0.0.0", () => {
  console.log(`PhoneController server running on ${PORT}`);
});