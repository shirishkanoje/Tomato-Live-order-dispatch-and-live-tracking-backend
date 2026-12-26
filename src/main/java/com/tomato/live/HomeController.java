
package com.tomato.live;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {

    @GetMapping("/")
    public String home() {
        return """
                <html>
                <head>
                    <title>Tomato Live</title>
                    <style>
                        body {
                            margin: 0;
                            font-family: Arial, sans-serif;
                            background: linear-gradient(135deg, #ff6347, #b22222);
                            color: white;
                            display: flex;
                            justify-content: center;
                            align-items: center;
                            min-height: 100vh;
                            text-align: center;
                        }
                        .card {
                            background: white;
                            color: #333;
                            padding: 45px;
                            border-radius: 20px;
                            box-shadow: 0 10px 35px #0004;
                        }
                        h1 { color: #e53935; font-size: 42px; }
                        p { font-size: 18px; }
                        .status { color: green; font-weight: bold; }
                    </style>
                </head>
                <body>
                    <div class="card">
                        <h1>🍅 Tomato Live</h1>
                        <p>Welcome to Tomato Live!</p>
                        <p>Your local delivery platform is starting.</p>
                        <p class="status">● Application is Running</p>
                    </div>
                </body>
                </html>
                """;
    }
}
