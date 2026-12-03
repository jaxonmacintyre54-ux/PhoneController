const http = require("http");
const crypto = require("crypto");

const PORT = process.env.PORT || 3000;
const SECRET = process.env.PHONECONTROLLER_SECRET;

const server = http.createServer((req, res) => {
  if (!SECRET) {
    res.writeHead(500);
    return res.end("Server secret not configured");
  }

  if (req.url === "/") {
    res.writeHead(200, { "Content-Type": "application/json" });
    return res.end(JSON.stringify({
      status: "online",
      app: "PhoneController"
    }));
  }

  const supplied = req.headers["x-phonecontroller-secret"];

  if (
    typeof supplied !== "string" ||
    supplied.length !== SECRET.length ||
    !crypto.timingSafeEqual(
      Buffer.from(supplied),
      Buffer.from(SECRET)
    )
  ) {
    res.writeHead(401);
    return res.end("Unauthorized");
  }

  res.writeHead(200, { "Content-Type": "application/json" });
  res.end(JSON.stringify({ status: "authorized" }));
});

server.listen(PORT, "0.0.0.0", () => {
  console.log(`PhoneController server running on ${PORT}`);
});