const endpoints = {
    genres: "/api/genres",
    recommendations: "/api/recommendations",
    aiRecommend: "/api/ai-recommend",
};

const elements = {
    preferenceForm: document.getElementById("preferenceForm"),
    genreOptions: document.getElementById("genreOptions"),
    recommendationList: document.getElementById("recommendationList"),
    resultHeading: document.getElementById("resultHeading"),
    resultSummary: document.getElementById("resultSummary"),
    aiQueryInput: document.getElementById("aiQueryInput"),
    aiSearchBtn: document.getElementById("aiSearchBtn"),
    aiLoading: document.getElementById("aiLoading"),
    aiResultsSection: document.getElementById("aiResultsSection"),
    aiRecommendationList: document.getElementById("aiRecommendationList"),
    aiResultHeading: document.getElementById("aiResultHeading"),
    clearAiResults: document.getElementById("clearAiResults"),
    browseResults: document.getElementById("browseResults"),
    browseDivider: document.getElementById("browseDivider"),
};

// ── Utility ──────────────────────────────────────────────────

async function fetchJson(url) {
    const response = await fetch(url);
    if (!response.ok) {
        throw new Error(`Request failed for ${url}`);
    }
    return response.json();
}

async function postJson(url, body) {
    const response = await fetch(url, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(body),
    });
    if (!response.ok) {
        throw new Error(`Request failed for ${url}`);
    }
    return response.json();
}

// ── Genre Options ────────────────────────────────────────────

function renderGenreOptions(genres) {
    const items = ["All Genres", ...genres];

    elements.genreOptions.innerHTML = items
        .map((genre, index) => `
            <label class="choice-chip">
                <input type="radio" name="genre" value="${genre === "All Genres" ? "" : genre}" ${index === 0 ? "checked" : ""}>
                <span>${genre}</span>
            </label>
        `)
        .join("");
}

function selectedValue(name) {
    const selected = elements.preferenceForm.querySelector(`input[name="${name}"]:checked`);
    return selected ? selected.value : "";
}

function buildRecommendationUrl() {
    const params = new URLSearchParams();
    const genre = selectedValue("genre");
    const industry = selectedValue("industry");

    if (genre) {
        params.set("genre", genre);
    }
    if (industry) {
        params.set("industry", industry);
    }

    return `${endpoints.recommendations}?${params.toString()}`;
}

function updateSummary(count, genre, industry) {
    const genreLabel = genre || "All Genres";
    const industryLabel = industry || "World Cinema";

    elements.resultHeading.textContent = `${genreLabel} recommendations`;
    elements.resultSummary.textContent = `${count} results in ${industryLabel}`;
}

// ── Movie Card Rendering ─────────────────────────────────────

function renderMovieCard(movie) {
    const posterHtml = movie.posterPath
        ? `<div class="movie-poster"><img src="${movie.posterPath}" alt="${movie.title}" loading="lazy"></div>`
        : `<div class="movie-poster no-poster"><span>🎬</span></div>`;

    const aiTag = movie.aiPowered
        ? `<span class="ai-badge">✨ AI Pick</span>`
        : "";

    const reasonClass = movie.aiPowered ? "movie-reason ai-reason" : "movie-reason";

    return `
        <article class="movie-card${movie.aiPowered ? " ai-card" : ""}">
            ${posterHtml}
            <div class="movie-body">
                <div class="movie-head">
                    <div>
                        <h3>${movie.title}</h3>
                        ${aiTag}
                    </div>
                    <span class="rating-badge">${movie.rating}/10</span>
                </div>
                <div class="meta-row">
                    <span>${movie.industry}</span>
                    <span>${movie.language}</span>
                    <span>${movie.year}</span>
                    ${movie.director ? `<span>${movie.director}</span>` : ""}
                </div>
                <div class="tag-row">
                    ${movie.genres.map((genre) => `<span class="tag">${genre}</span>`).join("")}
                </div>
                <p class="movie-description">${movie.description || ""}</p>
                <p class="${reasonClass}">${movie.reason}</p>
            </div>
        </article>
    `;
}

function renderRecommendations(recommendations) {
    if (!recommendations.length) {
        elements.recommendationList.innerHTML = `
            <div class="empty-state">
                No movies match this genre and industry combination.
            </div>
        `;
        return;
    }

    elements.recommendationList.innerHTML = recommendations
        .map((movie) => renderMovieCard(movie))
        .join("");
}

// ── Browse (existing flow) ──────────────────────────────────

async function loadRecommendations() {
    const genre = selectedValue("genre");
    const industry = selectedValue("industry");
    const data = await fetchJson(buildRecommendationUrl());
    updateSummary(data.count, genre, industry);
    renderRecommendations(data.recommendations);
}

// ── AI Search ────────────────────────────────────────────────

function showAiLoading() {
    elements.aiLoading.classList.remove("hidden");
    elements.aiResultsSection.classList.add("hidden");
    elements.aiSearchBtn.disabled = true;
    elements.aiSearchBtn.classList.add("loading");
}

function hideAiLoading() {
    elements.aiLoading.classList.add("hidden");
    elements.aiSearchBtn.disabled = false;
    elements.aiSearchBtn.classList.remove("loading");
}

function showAiResults(data) {
    hideAiLoading();

    if (!data.recommendations || data.recommendations.length === 0) {
        elements.aiRecommendationList.innerHTML = `
            <div class="empty-state">
                ${data.error || "No matching movies found. Try a different description!"}
            </div>
        `;
    } else {
        elements.aiRecommendationList.innerHTML = data.recommendations
            .map((movie) => renderMovieCard(movie))
            .join("");
    }

    elements.aiResultHeading.textContent = `"${data.query || ""}"`;
    elements.aiResultsSection.classList.remove("hidden");

    // Dim the browse section
    elements.browseDivider.classList.add("dimmed");
    elements.preferenceForm.classList.add("dimmed");
    elements.browseResults.classList.add("dimmed");

    // Scroll to results
    elements.aiResultsSection.scrollIntoView({ behavior: "smooth", block: "start" });
}

function clearAiResults() {
    elements.aiResultsSection.classList.add("hidden");
    elements.aiRecommendationList.innerHTML = "";
    elements.browseDivider.classList.remove("dimmed");
    elements.preferenceForm.classList.remove("dimmed");
    elements.browseResults.classList.remove("dimmed");
    elements.aiQueryInput.value = "";
    elements.aiQueryInput.focus();
}

async function handleAiSearch() {
    const query = elements.aiQueryInput.value.trim();
    if (!query) {
        elements.aiQueryInput.focus();
        return;
    }

    showAiLoading();

    try {
        const data = await postJson(endpoints.aiRecommend, { query });
        showAiResults(data);
    } catch (error) {
        hideAiLoading();
        console.error("AI search failed:", error);
        elements.aiResultsSection.classList.remove("hidden");
        elements.aiRecommendationList.innerHTML = `
            <div class="empty-state">
                AI recommendation failed. Please try again.
            </div>
        `;
    }
}

// ── Event Listeners ──────────────────────────────────────────

elements.aiSearchBtn.addEventListener("click", handleAiSearch);

elements.aiQueryInput.addEventListener("keydown", (e) => {
    if (e.key === "Enter" && !e.shiftKey) {
        e.preventDefault();
        handleAiSearch();
    }
});

elements.clearAiResults.addEventListener("click", clearAiResults);

// Suggestion chips
document.querySelectorAll(".suggestion-chip").forEach((chip) => {
    chip.addEventListener("click", () => {
        elements.aiQueryInput.value = chip.dataset.query;
        handleAiSearch();
    });
});

elements.preferenceForm.addEventListener("change", async () => {
    await loadRecommendations();
});

// ── Initialize ───────────────────────────────────────────────

async function initialize() {
    const genreData = await fetchJson(endpoints.genres);
    renderGenreOptions(genreData.genres);
    await loadRecommendations();
}

initialize().catch((error) => {
    console.error(error);
    elements.resultHeading.textContent = "Recommendations unavailable";
    elements.resultSummary.textContent = "";
    elements.recommendationList.innerHTML = `
        <div class="empty-state">
            Unable to load recommendations from the Java server.
        </div>
    `;
});
