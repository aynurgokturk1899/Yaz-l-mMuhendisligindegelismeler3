
function handleAjax(data) {
    if (data.status === "success") {
        console.log("İşlem başarıyla tamamlandı.");
    }
}

function confirmAction(message) {
    return confirm(message || "Bu işlemi yapmak istediğinizden emin misiniz?");
}

document.addEventListener('DOMContentLoaded', () => {
    console.log("Doktor Paneli Hazır.");
});
