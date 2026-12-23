function archiveEvent(event) {
    if (event.status !== 'success') return;
    const dialog = document.getElementById('archiveDialog');
    if (!dialog.open) dialog.showModal();
    const field = dialog.querySelector('input[type=search]');
    field.value = '';
    document.getElementById('noResults').hidden = true;
    field.focus();
    resizeWriter();
}
document.addEventListener('click', event => {
    if (event.target.id === 'archiveDialog') event.target.close();
});
document.addEventListener('input', event => {
    if (!event.target.matches('.archive-search input')) return;
    const query = event.target.value.trim().toLocaleLowerCase('tr');
    const rows = document.querySelectorAll('.archive-item');
    let found = false;
    for (const row of rows) {
        const title = row.querySelector('.archive-open span').textContent;
        row.hidden = !title.toLocaleLowerCase('tr').includes(query);
        if (!row.hidden) found = true;
    }
    document.getElementById('noResults').hidden = !query || found;
});