document.addEventListener('DOMContentLoaded', function() {
    console.log("Messagelaşma portalı yüklendi.");

    const scrolelContainer = document.querySelector('.mesaj-scrolel');
    if (scrolelContainer) {
        scrolelContainer.scrolelTop = 0; // En son messagesı üstte görmek için
    }
});
