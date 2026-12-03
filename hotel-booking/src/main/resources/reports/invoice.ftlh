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
            <div class="muted">Виставлено ${doc.issuedAt} (${doc.timeZone})</div>
        </td>
    </tr>
</table>
<table class="info">
    <tr>
        <td class="label">Отримувач</td>
        <td>${doc.hotelName}, ${doc.hotelAddress}</td>
    </tr>
    <tr>
        <td class="label">Платник</td>
        <td>${doc.guestName}, ${doc.guestEmail}</td>
    </tr>
    <tr>
        <td class="label">Бронювання</td>
        <td>${doc.room}, ${doc.nights}</td>
    </tr>
    <tr>
        <td class="label">Проживання</td>
        <td>${doc.checkIn} — ${doc.checkOut}</td>
    </tr>
    <tr>
        <td class="label">Сплатити до</td>
        <td><b>${doc.payUntil}</b></td>
    </tr>
</table>
<#include "_lines.ftlh">
<p class="muted note">Рахунок зберігається після першого видання. Повторний запит повертає цей самий документ без змін.</p>
</body>
</html>