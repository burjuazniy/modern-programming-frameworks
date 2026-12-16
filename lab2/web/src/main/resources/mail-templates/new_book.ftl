<#-- Styles are inline because mail clients drop or limit external and embedded CSS. -->
<!DOCTYPE html>
<html lang="uk">
<head>
    <meta charset="UTF-8">
    <title>Нова книга в каталозі</title>
</head>
<body style="margin:0; padding:24px; background:#f2f4f8; font-family:Arial, sans-serif; color:#222222;">
<div style="max-width:560px; margin:0 auto;">
    <img src="${logoUrl}" style="width:150px; margin-bottom:20px;" alt="Каталог книг">

    <div style="background:#ffffff; border:1px solid #c9d6ea; border-left:5px solid #1a5fb4; border-radius:6px; padding:20px 24px;">
        <h2 style="margin:0 0 12px; color:#1a5fb4;">Нова книга в каталозі</h2>
        <p style="margin:0 0 6px; font-size:18px;"><b>${title}</b></p>
        <p style="margin:0 0 6px;">Автор: ${author}</p>
        <#-- ?c prints the number without a thousands separator. -->
        <p style="margin:0 0 6px;">Рік видання: ${year?c}</p>
        <#if year < 2000>
        <p style="margin:12px 0; color:#a36b00;"><b>Раритетне видання!</b></p>
        </#if>
        <p style="margin:12px 0 0; color:#666666; font-size:13px;">Додано: ${added}</p>
    </div>

    <p style="margin:16px 0 0; text-align:center; color:#888888; font-size:12px;">
        Каталог книг &copy; ${currentYear?c}. Лист надіслано автоматично.
    </p>
</div>
</body>
</html>
