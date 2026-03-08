<div style="text-align: center;">

# MineOpBot

![Minecraft](https://img.shields.io/badge/Minecraft-1.21.4-green?style=flat-square)
![Fabric](https://img.shields.io/badge/Fabric-0.18.4-orange?style=flat-square)
![Java](https://img.shields.io/badge/Java-21-blue?style=flat-square)
![License](https://img.shields.io/badge/License-CC0%201.0-lightgrey?style=flat-square)

**Minecraft AI Assistant Mod**

A Fabric-based Minecraft mod that integrates an AI assistant into the game.

[English](#english) | [简体中文](./README.md#简体中文)

</div>

---

## English

### Overview

MineOpBot is a Fabric mod for Minecraft Java Edition that integrates an AI assistant through OpenAI-compatible APIs. Players can chat with the AI via in-game commands, and the AI can understand player intentions and execute game operations.

### Key Features

- **AI Chat Integration** - Support for OpenAI-compatible APIs (OpenAI, DeepSeek, Claude, etc.)
- **Streaming Response** - Real-time AI response display for smooth interaction
- **Action System** - AI can execute Minecraft commands via JSON format responses
- **Multi-Configuration Management** - Support multiple AI configs with runtime switching
- **User Information Mode (UIM)** - Provide complete player game state to AI
- **Session Management** - Independent chat history for each player

### Architecture

```
┌────────────────────────────────────────────────────────────────┐
│                         MineOpBot Mod                          │
├────────────────────────────────────────────────────────────────┤
│                                                                │
│  ┌──────────────┐    ┌──────────────┐    ┌──────────────────┐  │
│  │   Command    │    │      AI      │    │      Action      │  │
│  │    Module    │───▶│    Module    │───▶│      Module      │  │
│  │              │    │              │    │                  │  │
│  │ /mineopbot   │    │ Chat Manager │    │ Action Manager   │  │
│  │ /chat        │    │ Streaming    │    │ Action Parser    │  │
│  │ /config      │    │ Config Store │    │ Action Callback  │  │
│  │ /status      │    │ System Prompt│    │ Execute Command  │  │
│  └──────────────┘    └──────────────┘    └──────────────────┘  │
│         │                   │                     │            │
│         └───────────────────┴─────────────────────┘            │
│                             │                                  │
│                    ┌────────▼────────┐                         │
│                    │  LangChain4j    │                         │
│                    │  (OpenAI API)   │                         │
│                    └────────┬────────┘                         │
│                             │                                  │
└─────────────────────────────┼──────────────────────────────────┘
                              │
                     ┌────────▼───────——─┐
                     │ OpenAI-Compatible │
                     │  API Providers    │
                     │ (OpenAI/DeepSeek  │
                     │   /Claude/etc.)   │
                     └─────────────────——┘
```

### Modules

#### 1. Command Module (`org.mineopbot.command`)

Command registration and handling module, providing the entry point for player interaction with the mod.

```
command/
├── MineOpBotCommand.java      # Command registration center
└── handler/
    ├── AiReplyHandler.java    # AI reply coordinator
    ├── MessageHelper.java     # Message formatting utility
    └── command/
        ├── ChatCommandHandler.java    # Chat command handler
        ├── ConfigCommandHandler.java  # Config command handler
        └── StatusCommandHandler.java  # Status command handler
```

#### 2. AI Module (`org.mineopbot.ai`)

Core AI functionality module, responsible for interaction with AI APIs.

```
ai/
├── chat/
│   ├── AiChatManager.java              # Chat session management
│   ├── AiChatStreamingResponseHandler.java  # Streaming response handler
│   └── UserInformationMessage.java     # User information builder (UIM)
├── config/
│   ├── AiConfig.java           # Config data model
│   ├── AiConfigManager.java    # Config manager
│   └── AiConfigStore.java      # Config persistent storage
├── action/
│   ├── MineOpBotAction.java    # Action interface definition
│   ├── ActionManager.java      # Action registration and execution
│   ├── ActionParser.java       # AI response parser
│   ├── ActionCallback.java     # Async callback interface
│   └── command/
│       └── ExecuteCommandAction.java  # Command execution Action
└── util/
    └── UserMessageCommandParser.java  # Message command parser
```

#### 3. Mixin Module (`org.mineopbot.mixin`)

Mixin extension module for modifying or extending vanilla Minecraft behavior.

### Usage

#### Installation

1. Ensure Minecraft 1.21.4 and Fabric Loader 0.18.4+ are installed
2. Install Fabric API
3. Place the mod JAR file in the `mods` folder
4. Launch the game

#### Configuration

After first run, enter the following command in the game chat:
```
/mineopbot config add <name> <apiKey> <baseUrl> <model>
```

This will create a configuration file in `game directory/config/`:

**mineopbot_configs.json**
```json
{
  "configs": [
    {
      "name": "openai",
      "apiKey": "sk-your-api-key",
      "baseUrl": "https://api.openai.com/v1",
      "modelName": "gpt-4o"
    },
    {
      "name": "deepseek",
      "apiKey": "sk-your-api-key",
      "baseUrl": "https://api.deepseek.com/v1",
      "modelName": "deepseek-chat"
    }
  ]
}
```

> **Supports any OpenAI-compatible API service**

### Commands

| Command | Description | Example |
|---------|-------------|---------|
| `/mineopbot` | Show help information | `/mineopbot` |
| `/mineopbot chat <message>` | Chat with AI | `/mineopbot chat Hello` |
| `/mineopbot chat <message> UIM` | Chat with UIM mode | `/mineopbot chat Where am I UIM` |
| `/mineopbot status` | View current AI config status | `/mineopbot status` |
| `/mineopbot config list` | List all configurations | `/mineopbot config list` |
| `/mineopbot config add <name> <apiKey> <baseUrl> <model>` | Add new configuration | `/mineopbot config add myai sk-xxx https://api.xxx.com/v1 gpt-4` |
| `/mineopbot config remove <name>` | Remove configuration | `/mineopbot config remove myai` |
| `/mineopbot config switch <name>` | Switch active configuration | `/mineopbot config switch deepseek` |

### Implemented Features

#### AI Chat System
- [x] OpenAI-compatible API integration
- [x] Streaming response display
- [x] Session history management
- [x] Custom system prompts

#### Configuration Management
- [x] Multi-configuration support
- [x] Runtime configuration switching
- [x] JSON persistent storage
- [x] API Key secure display

#### Action System
- [x] Action registration mechanism
- [x] `command_execute` - Execute Minecraft commands
- [x] AI response JSON parsing
- [x] Async execution and callbacks

#### User Information Mode (UIM)
- [x] Player position and dimension info
- [x] Health and hunger values
- [x] Equipment information
- [x] Game mode and experience
- [x] Movement state

### TODO

- [ ] **Block Action** - Add block operation related Actions
- [ ] **Persistent Chat History** - Save player chat history
- [ ] **Permission System** - Different features for different permission levels
- [ ] **Knowledge Base** - Integrate RAG knowledge base for better Minecraft understanding

### Development

#### Requirements
- JDK 21+
- Gradle 9.1.0+

#### Build
```bash
# Windows
.\gradlew build

# Linux/macOS
./gradlew build
```

#### Run Test Environment
```bash
.\gradlew runServer   # Server
.\gradlew runClient   # Client
```

### Tech Stack

| Technology | Version | Purpose |
|------------|---------|---------|
| Minecraft | 1.21.4 | Target game version |
| Fabric Loader | 0.18.4 | Mod loader |
| Fabric API | 0.119.4+1.21.4 | Fabric API module |
| LangChain4j | 1.11.0 | AI API integration |
| Java | 21 | Programming language |

### Project Structure

```
mineopbot/
├── src/main/
│   ├── java/org/mineopbot/
│   │   ├── MineOpBot.java              # Main entry
│   │   ├── MineOpBotClient.java        # Client entry
│   │   ├── ai/                         # AI module
│   │   ├── command/                    # Command module
│   │   └── mixin/                      # Mixin module
│   └── resources/
│       ├── fabric.mod.json             # Fabric mod metadata
│       ├── mineopbot.mixins.json       # Mixin config
│       └── assets/mineopbot/
│           ├── config/                 # Config examples
│           └── prompt/                 # System prompts
├── build.gradle                        # Build config
├── gradle.properties                   # Gradle properties
└── LICENSE                             # License
```

---

## License

This project is licensed under the **CC0 1.0 Universal** License.

---

## Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

---

<div align="center">

**Made with love by PYmili**

</div>