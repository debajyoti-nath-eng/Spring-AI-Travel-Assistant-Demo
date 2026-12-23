// Small vanilla JavaScript client for the demo endpoints. No framework, no build step.
'use strict';

const $ = (selector) => document.querySelector(selector);

// ----- helpers ------------------------------------------------------------------------------------------------

/** POSTs JSON and returns the parsed reply; throws an Error with the problem detail text on failure. */
async function postJson(url, body) {
    const response = await fetch(url, {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify(body)
    });
    return readReply(response);
}

async function getJson(url) {
    return readReply(await fetch(url));
}

async function readReply(response) {
    const text = await response.text();
    const data = text ? JSON.parse(text) : null;
    if (!response.ok) {
        throw new Error(data && (data.detail || data.title) ? `${data.title}: ${data.detail}` : response.statusText);
    }
    return data;
}

function formData(form) {
    return Object.fromEntries(new FormData(form).entries());
}

/** Runs an async action while showing a busy state on the form's submit button. */
async function busy(form, output, action) {
    const button = form.querySelector('button[type=submit]');
    button.disabled = true;
    output.classList.remove('error');
    output.textContent = 'Thinking...';
    try {
        await action();
    } catch (e) {
        output.classList.add('error');
        output.textContent = e.message;
    } finally {
        button.disabled = false;
    }
}

function element(tag, text, className) {
    const el = document.createElement(tag);
    if (text !== undefined) el.textContent = text;
    if (className) el.className = className;
    return el;
}

// ----- tabs ---------------------------------------------------------------------------------------------------

function showTab(name) {
    document.querySelectorAll('#tabs button').forEach(b => b.classList.toggle('active', b.dataset.tab === name));
    document.querySelectorAll('.panel').forEach(p => p.classList.toggle('active', p.id === name));
    if (name === 'rag') refreshKnowledgeStatus();
    if (name === 'agent') loadBookings();
}

document.querySelectorAll('#tabs button').forEach(b => b.addEventListener('click', () => {
    history.replaceState(null, '', '#' + b.dataset.tab);
    showTab(b.dataset.tab);
}));
function showTabFromHash() {
    const name = location.hash.substring(1);
    if (name && document.getElementById(name)?.classList.contains('panel')) showTab(name);
}

window.addEventListener('hashchange', showTabFromHash);
showTabFromHash();

// ----- chat and streaming -------------------------------------------------------------------------------------

$('#chat-form').addEventListener('submit', (event) => {
    event.preventDefault();
    const form = event.target;
    const {message, stream} = formData(form);
    const out = $('#chat-out');
    const meta = $('#chat-meta');
    meta.textContent = '';

    if (!stream) {
        busy(form, out, async () => {
            const answer = await postJson('/api/chat', {message});
            out.textContent = answer.reply;
            meta.textContent = `model: ${answer.model ?? '?'} - prompt tokens: ${answer.promptTokens ?? '?'}, `
                + `completion tokens: ${answer.completionTokens ?? '?'}`;
        });
        return;
    }

    // Streaming with EventSource: one "token" event per chunk, then "done" (or "error").
    const button = form.querySelector('button[type=submit]');
    button.disabled = true;
    out.classList.remove('error');
    out.textContent = '';
    const started = performance.now();
    let chunks = 0;
    const source = new EventSource('/api/chat/stream?message=' + encodeURIComponent(message));
    const finish = (text) => {
        source.close();
        button.disabled = false;
        meta.textContent = text;
    };
    source.addEventListener('token', (e) => {
        chunks++;
        out.textContent += JSON.parse(e.data).text;
    });
    source.addEventListener('done', () =>
        finish(`streamed ${chunks} chunks in ${Math.round(performance.now() - started)} ms`));
    source.addEventListener('error', (e) => {
        if (e.data) {
            out.classList.add('error');
            out.textContent = JSON.parse(e.data).text;
        } else if (chunks === 0) {
            out.classList.add('error');
            out.textContent = 'The stream could not be opened.';
        }
        finish('');
    });
});

// ----- prompt template ----------------------------------------------------------------------------------------

$('#template-form').addEventListener('submit', (event) => {
    event.preventDefault();
    const data = formData(event.target);
    busy(event.target, $('#template-out'), async () => {
        const reply = await postJson('/api/chat/destination', {...data, days: Number(data.days)});
        $('#template-out').textContent = reply.text;
    });
});

// ----- structured output --------------------------------------------------------------------------------------

$('#planner-form').addEventListener('submit', (event) => {
    event.preventDefault();
    const data = formData(event.target);
    const out = $('#planner-out');
    $('#planner-json').textContent = '';
    busy(event.target, out, async () => {
        const plan = await postJson('/api/planner/plan', {...data, days: Number(data.days)});
        $('#planner-json').textContent = JSON.stringify(plan, null, 2);
        out.textContent = '';
        out.append(element('h3', `${plan.destination}: ${plan.days} days`));
        out.append(element('p', `Best season: ${plan.bestSeason} - estimated budget: ${plan.estimatedBudgetEur} EUR per person`, 'meta'));
        const days = element('div', undefined, 'cards');
        (plan.itinerary || []).forEach(day => {
            const card = element('div', undefined, 'card');
            // Small models sometimes repeat "Day 1:" inside the title; do not show it twice.
            const title = String(day.title ?? '').replace(/^day\s*\d+\s*[:.-]\s*/i, '');
            card.append(element('h4', `Day ${day.day}: ${title}`));
            const list = element('ul');
            (day.activities || []).forEach(a => list.append(element('li', a)));
            card.append(list);
            days.append(card);
        });
        out.append(days);
        out.append(element('p', 'Packing list: ' + (plan.packingList || []).join(', ')));
    });
});

$('#ideas-form').addEventListener('submit', (event) => {
    event.preventDefault();
    const data = formData(event.target);
    const out = $('#ideas-out');
    busy(event.target, out, async () => {
        const ideas = await postJson('/api/planner/ideas', {...data, count: Number(data.count)});
        out.textContent = '';
        ideas.forEach(i => {
            const li = element('li');
            li.append(element('strong', i.destination), document.createTextNode(' - ' + i.why));
            out.append(li);
        });
    });
});

// ----- tool calling -------------------------------------------------------------------------------------------

document.querySelectorAll('[data-example]').forEach(b => b.addEventListener('click', () => {
    $('#agent-form textarea').value = b.dataset.example;
}));

$('#agent-form').addEventListener('submit', (event) => {
    event.preventDefault();
    const meta = $('#agent-meta');
    meta.textContent = '';
    busy(event.target, $('#agent-out'), async () => {
        const answer = await postJson('/api/agent', formData(event.target));
        $('#agent-out').textContent = answer.reply;
        meta.textContent = answer.toolCalls.length
            ? 'Tools called: ' + answer.toolCalls.join(', ')
            : 'No tool was called.';
    });
});

let bookingsLoaded = false;

async function loadBookings() {
    if (bookingsLoaded) return;
    const bookings = await getJson('/api/agent/bookings');
    $('#bookings').textContent = bookings
        .sort((a, b) => a.reference.localeCompare(b.reference))
        .map(b => `${b.reference}  ${b.traveller.padEnd(12)} ${b.destination.padEnd(24)} ${b.departure} - ${b.returnDate}  ${b.status}`)
        .join('\n');
    bookingsLoaded = true;
}

// ----- chat memory --------------------------------------------------------------------------------------------

async function renderConversation(id) {
    const log = $('#memory-log');
    const messages = await getJson(`/api/conversations/${encodeURIComponent(id)}`);
    log.textContent = '';
    if (!messages.length) log.append(element('p', 'No messages stored for this conversation.', 'meta'));
    messages.forEach(m => {
        const row = element('div', undefined, 'msg ' + m.role.toLowerCase());
        row.append(element('span', m.role === 'USER' ? 'You' : 'Wanda', 'who'), element('span', m.text));
        log.append(row);
    });
    log.scrollTop = log.scrollHeight;
}

$('#memory-form').addEventListener('submit', (event) => {
    event.preventDefault();
    const form = event.target;
    const {id, message} = formData(form);
    const log = $('#memory-log');
    const button = form.querySelector('button[type=submit]');
    button.disabled = true;
    log.append(element('p', 'Thinking...', 'meta'));
    postJson(`/api/conversations/${encodeURIComponent(id)}/messages`, {message})
        .then(() => {
            form.elements.message.value = '';
            return renderConversation(id);
        })
        .catch(e => log.append(element('p', e.message, 'error')))
        .finally(() => button.disabled = false);
});

$('#memory-form input[name=id]').addEventListener('change', (e) => renderConversation(e.target.value));

$('#memory-clear').addEventListener('click', async () => {
    const id = $('#memory-form input[name=id]').value;
    await fetch(`/api/conversations/${encodeURIComponent(id)}`, {method: 'DELETE'});
    renderConversation(id);
});

// ----- RAG ----------------------------------------------------------------------------------------------------

async function refreshKnowledgeStatus() {
    const status = await getJson('/api/knowledge');
    $('#rag-status').textContent = status.chunks
        ? `${status.chunks} chunks loaded from ${status.files.join(', ')}`
        : 'The knowledge base is empty (the embedding model was not reachable at startup). '
          + 'Start Ollama, then POST /api/knowledge/reload.';
}

function renderSources(sources) {
    const box = $('#rag-sources');
    box.textContent = '';
    if (!sources.length) return;
    box.append(element('h3', 'Retrieved chunks'));
    sources.forEach(s => {
        const card = element('div', undefined, 'card source');
        card.append(element('h4', `${s.source}${s.score != null ? '  (score ' + s.score + ')' : ''}`));
        card.append(element('p', s.text));
        box.append(card);
    });
}

document.querySelectorAll('[data-rag]').forEach(b => b.addEventListener('click', () => {
    $('#rag-form input[name=question]').value = b.dataset.rag;
}));

$('#rag-form').addEventListener('submit', (event) => {
    event.preventDefault();
    $('#rag-sources').textContent = '';
    busy(event.target, $('#rag-out'), async () => {
        const answer = await postJson('/api/knowledge/ask', formData(event.target));
        $('#rag-out').textContent = answer.answer;
        renderSources(answer.sources);
    });
});

$('#rag-search').addEventListener('click', async () => {
    const q = $('#rag-form input[name=question]').value;
    const out = $('#rag-out');
    out.classList.remove('error');
    out.textContent = 'Similarity search only: no chat model involved.';
    try {
        renderSources(await getJson('/api/knowledge/search?topK=3&q=' + encodeURIComponent(q)));
    } catch (e) {
        out.classList.add('error');
        out.textContent = e.message;
    }
});

// ----- embeddings ---------------------------------------------------------------------------------------------

$('#embed-form').addEventListener('submit', (event) => {
    event.preventDefault();
    busy(event.target, $('#embed-out'), async () => {
        const result = await postJson('/api/embeddings/similarity', formData(event.target));
        $('#embed-out').textContent = `Cosine similarity: ${result.cosine}  (vectors of ${result.dimensions} dimensions)`;
    });
});
