document.addEventListener('DOMContentLoaded', function() {
    console.log("Onay listesi sayfası yüklendi.");
});

function confirmApproval(name) {
    return confirm(name + " isimli kullanıcının kaydını approvemak istediğinize emin misiniz?");
}
