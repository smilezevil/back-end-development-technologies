<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml" lang="uk">
<head>
    <meta charset="UTF-8"/>
    <title>${doc.title} ${doc.number}</title>
    <style><#include "_style.ftlh"></style>
</head>
<body>
<table class="header">
    <tr>
        <td>
            <div class="hotel-name">${doc.hotelName}</div>
            <div class="muted">${doc.hotelAddress}</div>
        </td>
        <td class="right">
            <h1>${doc.title}</h1>
            <div>№ ${doc.number}</div>
            <div class="muted">Сформовано ${doc.issuedAt} (${doc.timeZone})</div>
        </td>
    </tr>
</table>
<table class="info">
    <tr>
        <td class="label">Гість</td>
        <td>${doc.guestName}, ${doc.guestEmail}</td>
    </tr>
    <tr>
        <td class="label">Номер</td>
        <td>${doc.room}</td>
    </tr>
    <tr>
        <td class="label">Заїзд</td>
        <td>${doc.checkIn}</td>
    </tr>
    <tr>
        <td class="label">Виїзд</td>
        <td>${doc.checkOut}</td>
    </tr>
    <tr>
        <td class="label">Тривалість</td>
        <td>${doc.nights}</td>
    </tr>
    <tr>
        <td class="label">Статус</td>
        <td>${doc.status}</td>
    </tr>
</table>
<#include "_lines.ftlh">
<p class="muted note">Підтвердження сформовано з актуальних даних бронювання. Покажіть його на рецепції під час заїзду.</p>
</body>
</html>