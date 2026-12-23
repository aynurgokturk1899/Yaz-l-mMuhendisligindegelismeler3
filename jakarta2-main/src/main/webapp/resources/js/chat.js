const talkNode = id => document.getElementById('talk:' + id);
function resizeWriter() {
    const field = talkNode('question');
    field.style.height = 'auto';
    field.style.height = field.scrollHeight + 'px';
    talkNode('send').disabled = !field.value.trim();
}
function talkEvent(event) {
    const form = document.getElementById('talk');
    const scroll = form.querySelector('.talk-scroll');
    if (event.status === 'begin') {
        form.inert = true;
        if (event.source.id === 'talk:send') {
            const waiting = document.getElementById('waiting');
            waiting.querySelector('.mine').textContent = talkNode('question').value;
            waiting.hidden = false;
            form.classList.add('sending');
            scroll.scrollTop = scroll.scrollHeight;
        }
    } else if (event.status === 'success') {
        form.inert = false;
        form.classList.remove('sending');
        resizeWriter();

        const last = [...form.querySelectorAll('.theirs')].pop();
        if (last) scroll.scrollTop = Math.min(scroll.scrollHeight, last.offsetTop - 90);
        talkNode('question').focus({preventScroll:true});
    }
}
function talkError() {
    document.getElementById("archiveDialog")?.close();
    const form = document.getElementById('talk');
    form.inert = false;
    form.classList.remove('sending');
    document.getElementById('waiting').hidden = true;
    document.getElementById('talkError').textContent = 'Bağlantı kesildi. Tekrar dene veya sayfayı yenile.';
}
document.addEventListener('input', e => {
    if (e.target === talkNode('question')) resizeWriter();
});
document.addEventListener('keydown', e => {
    if (e.target === talkNode('question') && e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
        e.preventDefault();
        talkNode('send').click();
    }
});
document.addEventListener('click', async e => {
    const idea = e.target.closest('.idea');
    if (idea) {
        talkNode('question').value = idea.querySelector('span').textContent;
        resizeWriter();
        talkNode('send').click();
    }
    const copy = e.target.closest('.copy');
    if (copy) {
        const original = copy.innerHTML;
        try {
            await navigator.clipboard.writeText(copy.previousElementSibling.textContent);
            copy.textContent = 'Kopyalandı';
        } catch { copy.textContent = 'Kopyalanamadı'; }
        setTimeout(() => { copy.innerHTML = original; }, 1800);
    }
});
resizeWriter();