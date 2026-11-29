# Redis in Java

A lightweight Redis-compatible server built from scratch in Java, implementing core Redis functionality over TCP using the RESP (Redis Serialization Protocol).

The goal of this project is to understand how Redis works internally by building its core components rather than relying on an existing Redis implementation.

## Features

### Core Functionality
- **TCP Server:** Accepts client connections using Java Sockets.
- **Concurrent Clients:** Handles multiple client connections using multithreading.
- **RESP Protocol:** Parses incoming Redis commands and generates RESP-compatible responses.
- **Command Handling:** Modular command execution and dispatching.

### Supported Functionality

| Feature | Description |
|---|---|
| PING / ECHO | Server health checks and message echoing. |
| SET / GET | Store and retrieve key-value pairs. |
| Key Expiration | Supports EX and PX expiration options. |
| Redis Lists | List data structure and list operations. |
| CONFIG GET | Retrieves server configuration parameters. |
| AOF Persistence | Persists write operations and restores data by replaying the append-only log. |

### Additional Capabilities
- Thread-safe in-memory storage using `ConcurrentHashMap`.
- Lazy expiration of keys.
- Configurable server settings through command-line flags.
- Configurable AOF directory, filename, and synchronization policy.
- Data recovery through AOF replay after server restart.

## Tech Stack

- **Language:** Java
- **Networking:** Java Sockets
- **Concurrency:** Java Threads
- **Data Structures:** HashMap, ConcurrentHashMap, Deque
- **Protocol:** RESP (Redis Serialization Protocol)
- **Persistence:** Append Only File (AOF)

## Project Structure

```text
src/main/java/com/xyzlearns/redis/
│
├── Main.java
│
├── commands/
│   └── CommandHandler.java
│
├── config/
│   └── RedisConfig.java
│
├── entity/
│   └── RedisEntry.java
│
├── storage/
│   ├── RedisStore.java
│   └── AOFManager.java
│
└── utils/
    └── RespParser.java
```

## Getting Started

### Prerequisites
- Java 17 or later
- Redis CLI (for testing)

### Run the Server

Clone the repository:

```bash
git clone <YOUR_REPOSITORY_URL>
cd redis-java
```

Start the server:

```bash
./your_program.sh
```

The server listens on port `6379` by default.

### Configure the Server

Configuration options can be overridden using command-line flags:

```bash
./your_program.sh \
  --dir /tmp/redis-data \
  --appendonly yes \
  --appenddirname appendonlydir \
  --appendfilename appendonly.aof \
  --appendfsync everysec
```

| Flag | Default |
|---|---|
| `--dir` | Current working directory |
| `--appendonly` | `no` |
| `--appenddirname` | `appendonlydir` |
| `--appendfilename` | `appendonly.aof` |
| `--appendfsync` | `everysec` |

## Testing

Connect using Redis CLI:

```bash
redis-cli -p 6379
```

Example commands:

```redis
PING
ECHO Hello Redis
SET name Asmit
GET name
SET session active EX 60
GET session
CONFIG GET dir
CONFIG GET appendonly
```

Test persistence by enabling AOF, writing data, restarting the server, and checking whether the data is restored.

## Learning Objectives

This project explores several fundamental systems concepts:

- TCP client-server communication.
- Application-layer protocol parsing.
- RESP serialization and deserialization.
- Concurrent request handling.
- In-memory data management.
- Redis data structures.
- Key expiration and time-based operations.
- Append-only logging and data recovery.
- Runtime configuration management.

## Roadmap

- [x] Core Redis commands (PING, ECHO, SET, GET)
- [x] Key expiration (EX / PX)
- [x] Configuration management
- [x] Command-line configuration flags
- [x] Redis Lists
- [x] Append Only File (AOF) persistence
- [ ] RDB snapshot persistence
- [ ] Transactions
- [ ] Optimistic locking (WATCH / MULTI / EXEC)
- [ ] Pub/Sub
- [ ] Replication
- [ ] Sorted Sets
- [ ] Bitmaps
- [ ] Geospatial commands
- [ ] Authentication

## Motivation

Redis is more than a key-value store. It is an interesting example of how networking, data structures, concurrency, serialization, and persistence come together in a real-world system.

Building this project from scratch is my way of understanding these systems concepts through practical implementation.

---

**Built with Java ☕**