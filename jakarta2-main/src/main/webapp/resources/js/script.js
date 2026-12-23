function openModal() {
    document.getElementById('profilModal').classList.add('open');
}

function closeModal() {
    document.getElementById('profilModal').classList.remove('open');
}

function checkOverlayClick(event, element) {
    if (event.target === element) {
        closeModal();
    }
}
