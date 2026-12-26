package com.tomato.live.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public String home() {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8" />
                    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                    <title>Tomato Live — Backend API</title>
                    <style>
                        body {
                            margin: 0;
                            font-family: Arial, sans-serif;
                            background: linear-gradient(135deg, #ff6347, #b22222);
                            color: #fff;
                            display: flex;
                            justify-content: center;
                            align-items: center;
                            min-height: 100vh;
                            text-align: center;
                            padding: 16px;
                        }
                        .card {
                            background: rgba(0, 0, 0, 0.35);
                            backdrop-filter: blur(8px);
                            padding: 36px 28px;
                            border-radius: 16px;
                            max-width: 480px;
                            width: 100%;
                            box-shadow: 0 12px 30px rgba(0, 0, 0, 0.3);
                        }
                        h1 { margin: 0 0 10px; font-size: 2rem; }
                        p { margin: 0 0 24px; line-height: 1.5; opacity: 0.95; }
                        .links { display: flex; flex-direction: column; gap: 12px; }
                        a {
                            display: block;
                            padding: 12px 18px;
                            border-radius: 8px;
                            text-decoration: none;
                            font-weight: bold;
                            transition: transform 0.15s ease;
                        }
                        a:hover { transform: translateY(-2px); }
                        .btn-docs { background: #fff; color: #b22222; }
                        .btn-health { background: #2ea043; color: #fff; }
                        .btn-json { background: rgba(255, 255, 255, 0.2); color: #fff; border: 1px solid rgba(255,255,255,0.4); }
                    </style>
                </head>
                <body>
                    <div class="card">
                        <h1>🍅 Tomato Live</h1>
                        <p>Order Dispatch &amp; Live Tracking Backend is <strong>RUNNING</strong>.<br/>Check all API endpoints below.</p>
                        <div class="links">
                            <a class="btn-docs" href="/docs">Open Swagger UI (/docs)</a>
                            <a class="btn-health" href="/health">Health Check (/health)</a>
                            <a class="btn-json" href="/v3/api-docs">OpenAPI JSON (/v3/api-docs)</a>
                        </div>
                    </div>
                </body>
                </html>
                """;
    }
}
