# 1. Socket Calculator

Computer Networks Programming Assignment #1 (PA#1)

A Client-Server (C/S) model calculator implemented using Java's TCP Socket API.

---

## 2. Core Features

* **Multi-Client Handling:** Uses a `ServerSocket` and a `ThreadPool` to process concurrent connection and calculation requests from multiple clients in parallel.
* **Arithmetic Operations:** Supports the four basic operations: `ADD`, `SUB`, `MUL`, and `DIV`.
* **External Configuration:** The client reads the server's IP and Port from an external `server_info.dat` file. (Uses `localhost:1503` as a default if the file is not found).
* **Custom Protocol:** Implements `MYP/1.0`, a custom protocol inspired by HTTP response codes, to handle `200 OK` (Success) and `4xx/5xx` (Error) responses.

---

## 3. How to Run

1.  Run `CalculatorServer.java` first.
2.  Run `CalculatorClient.java` to connect to the server.
    * (Note: The `server_info.dat` file must be present in the client's execution directory.)

---

## 4. Detailed Protocol Specification

The detailed technical specification for the `MYP/1.0` protocol (covering both Request and Response formats) is documented in the project **Wiki**.

* **[➡️ Read the MYP/1.0 Protocol Specification (Wiki)](https://github.com/hyunjunkim53/socket-calculator/wiki)**
