<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml" lang="uk">
<head>
    <meta charset="UTF-8"/>
    <title>${report.title}</title>
    <style>
        <#include "_style.ftlh">
        @page {
            size: A4 landscape;
            margin: 14mm 12mm 18mm 12mm;
        }
        table.lines td, table.lines th {
            font-size: 8.5pt;
            padding: 1.2mm 1.5mm;
        }
    </style>
</head>
<body>
<h1>${report.title}</h1>
<table class="info">
    <tr>
        <td class="label">Період</td>
        <td>${report.period}</td>
    </tr>
    <tr>
        <td class="label">Статус</td>
        <td>${report.status}</td>
    </tr>
    <tr>
        <td class="label">Записів</td>
        <td>${report.count?c}, на суму ${report.totalAmount} грн</td>
    </tr>
    <tr>
        <td class="label">Сформував</td>
        <td>${report.generatedBy}, ${report.generatedAt} (${report.timeZone})</td>
    </tr>
</table>
<table class="lines">
    <thead>
    <tr>
        <th class="number">№</th>
        <th>Бронювання</th>
        <th>Гість</th>
        <th>Готель</th>
        <th>Номер</th>
        <th>Заїзд</th>
        <th>Виїзд</th>
        <th class="right">Ночей</th>
        <th>Статус</th>
        <th class="right">Сума, грн</th>
    </tr>
    </thead>
    <tbody>
    <#list report.rows as row>
        <tr class="${row?item_parity}">
            <td class="number">${row.number?c}</td>
            <td>${row.booking}</td>
            <td>${row.guest}</td>
            <td>${row.hotel}</td>
            <td>${row.room}</td>
            <td>${row.checkIn}</td>
            <td>${row.checkOut}</td>
            <td class="right">${row.nights}</td>
            <td>${row.status}</td>
            <td class="right">${row.amount}</td>
        </tr>
    </#list>
    </tbody>
</table>
</body>
</html>