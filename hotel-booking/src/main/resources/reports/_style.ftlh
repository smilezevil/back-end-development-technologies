@page {
size: A4;
margin: 18mm 15mm 20mm 15mm;
@bottom-center {
content: "Сторінка " counter(page) " з " counter(pages);
font-family: 'DejaVu Sans', sans-serif;
font-size: 8pt;
color: #666666;
}
}

body {
font-family: 'DejaVu Sans', sans-serif;
font-size: 10pt;
color: #222222;
}

h1 {
font-size: 16pt;
margin: 0 0 2mm 0;
color: #2f4858;
}

table {
width: 100%;
border-collapse: collapse;
}

.muted {
color: #666666;
font-size: 8.5pt;
}

.right {
text-align: right;
}

table.header td {
vertical-align: top;
}

.hotel-name {
font-size: 13pt;
font-weight: bold;
}

table.info {
margin-top: 6mm;
}

table.info td {
padding: 1mm 0;
vertical-align: top;
}

table.info td.label {
width: 35mm;
color: #666666;
}

table.lines {
margin-top: 6mm;
-fs-table-paginate: paginate;
}

thead {
display: table-header-group;
}

tr {
page-break-inside: avoid;
}

table.lines th {
background-color: #2f4858;
color: #ffffff;
font-weight: bold;
text-align: left;
padding: 2mm;
}

table.lines td {
padding: 1.5mm 2mm;
border-bottom: 0.3mm solid #d9d9d9;
}

table.lines tr.even td {
background-color: #f3f6f8;
}

table.lines .number {
width: 10mm;
}

table.totals {
margin-top: 4mm;
}

table.totals td {
padding: 1.2mm 2mm;
}

table.totals td.label {
text-align: right;
}

table.totals td.amount {
width: 35mm;
text-align: right;
}

table.totals tr.total td {
font-weight: bold;
font-size: 12pt;
border-top: 0.5mm solid #2f4858;
}

.note {
margin-top: 8mm;
}