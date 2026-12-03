<table class="lines">
    <thead>
    <tr>
        <th class="number">№</th>
        <th>Ніч</th>
        <th>Послуга</th>
        <th class="right">Сума, грн</th>
    </tr>
    </thead>
    <tbody>
    <#list doc.lines as line>
        <tr class="${line?item_parity}">
            <td class="number">${line.number?c}</td>
            <td>${line.night}</td>
            <td>${line.description}</td>
            <td class="right">${line.amount}</td>
        </tr>
    </#list>
    </tbody>
</table>
<table class="totals">
    <tr>
        <td class="label">Разом</td>
        <td class="amount">${doc.subtotal}</td>
    </tr>
    <#if doc.discounted>
        <tr>
            <td class="label">${doc.discountLabel}</td>
            <td class="amount">−${doc.discount}</td>
        </tr>
    </#if>
    <tr class="total">
        <td class="label">До сплати, грн</td>
        <td class="amount">${doc.total}</td>
    </tr>
</table>