# 🎬 AI-Powered Movie Recommendation Engine

A premium, modern movie discovery platform that transforms static filtering into a conversational AI experience. Built with **Spring Boot 3** and powered by **Google Gemini 1.5 Flash**, this advisor understands natural language queries and provides personalized movie pitches from a curated catalog.

---

## ✨ Key Features

### 🤖 AI Conversational Discovery
- **Natural Language Search**: Move beyond simple dropdowns. Type "I need a mind-bending sci-fi for a rainy night" or "Find me some classic Bollywood comedies."
- **Personalized AI Pitches**: Gemini doesn't just find the movie; it tells you *why* it fits your specific request with a tailored, conversational reason.
- **Smart Catalog Mapping**: The AI scans our internal catalog (enriched by TMDB) to find the most relevant matches based on mood, theme, and plot.

### 💎 Premium Design System
- **Glassmorphism UI**: A stunning dark-mode interface with frosted glass effects, vibrant gradients, and modern typography.
- **Micro-Animations**: Smooth transitions, pulse loading states, and interactive hover effects for an elite user experience.
- **Dynamic Chips**: Quick-access suggestion chips for popular AI search prompts.

### 🔌 Seamless Integrations
- **TMDB API Integration**: Automatically enriches the catalog with high-quality poster images, real-time ratings, and detailed descriptions.
- **Google Gemini REST Client**: Uses a lightweight `RestTemplate` implementation to call Google's Generative Language API without heavy external libraries.

---

## 🛠️ Tech Stack

- **Backend**: Java 21, Spring Boot 3.4, Maven
- **AI Layer**: Google Gemini 1.5 Flash
- **Frontend**: HTML5, Modern CSS3 (Glassmorphism), JavaScript (ES6+)
- **Data Source**: TMDB (The Movie Database) API

---

## 🚀 Getting Started

### Prerequisites
- **Java 21 or higher**
- **Maven** installed
- **API Keys**: You will need a TMDB API Key and a Google Gemini API Key.

### Setup & Configuration

1. **Clone the repository**:
   ```bash
   git clone https://github.com/your-repo/MovieRecommendationEngine.git
   ```

2. **Configure API Keys**:
   Edit `src/main/resources/application.properties` and add your keys:
   ```properties
   tmdb.api.key=YOUR_TMDB_API_KEY
   gemini.api.key=YOUR_GEMINI_API_KEY
   gemini.api.model=gemini-1.5-flash-latest
   ```

3. **Run the Application**:
   You can use the provided scripts or run maven directly:
   
   **PowerShell**:
   ```powershell
   .\run.ps1
   ```
   
   **Maven**:
   ```bash
   mvn spring-boot:run
   ```

4. **Open the App**:
   Navigate to **[http://localhost:8080](http://localhost:8080)** in your browser.

---

## 📝 Usage Tips
- **Be Specific with the AI**: Try complex requests like "Movies like Inception but with more action" or "Heartfelt dramas set in rural India."
- **Suggestion Chips**: Use the interactive chips at the top to quickly explore different moods.
- **Hybrid Browsing**: The original genre and industry filters are still available below the AI search for quick browsing.

---

## 🐳 Docker Support
Build and run the containerized version:
```bash
docker build -t movie-ai-app .
docker run -p 8080:8080 -e TMDB_API_KEY=your_key -e GEMINI_API_KEY=your_key movie-ai-app
```

