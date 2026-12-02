## Subresource Integrity

If you are loading Highlight.js via CDN you may wish to use [Subresource Integrity](https://developer.mozilla.org/en-US/docs/Web/Security/Subresource_Integrity) to guarantee that you are using a legimitate build of the library.

To do this you simply need to add the `integrity` attribute for each JavaScript file you download via CDN. These digests are used by the browser to confirm the files downloaded have not been modified.

```html
<script
  src="//cdnjs.cloudflare.com/ajax/libs/highlight.js/11.12.0/highlight.min.js"
  integrity="sha384-KnPvYPx1poT554tHDV1nuYV9sOkh4cZPBvLZQlXgJmoRQZPdgQNwL50/xq9kynp9"></script>
<!-- including any other grammars you might need to load -->
<script
  src="//cdnjs.cloudflare.com/ajax/libs/highlight.js/11.12.0/languages/go.min.js"
  integrity="sha384-orYKHAs3chK3oDMQLy5ywrzoY8z9zvzfmNIjmVxKXioAUtwDhP+xf6THWYSI/43Y"></script>
```

The full list of digests for every file can be found below.

### Digests

```
sha384-Vqe1AEoiNcLtV2DfIX2ddu9YnDvXbzuMi4hx542iG7/t9WlE1sobqt9DHidv8/23 /es/languages/bash.js
sha384-8FqiBkFvhBoCq7xHJ8pB0H0/hBH2FJ0IHl2CcZWpINYY6uyw38RJgZNe5fddwEaa /es/languages/bash.min.js
sha384-z9bZmXQ6WniHUvySgc0/iokrwX54kIx/ZDvUIHIwAjgHRFjLZgNKiTX3UBi5aY/4 /es/languages/java.js
sha384-WmZNtzcna3shPin4x0B8fSeXgtW14zoyha+gmtNTU53pa/ZImw0O8FmX0x06ETq+ /es/languages/java.min.js
sha384-mxaIAuwA1l6te9LMbWwt9PNtaoRiwRk1/345TMC2UQtNTi1kjbhizCrSxaHAegHF /es/languages/javascript.js
sha384-r8C5XKdITWu1xHcHMIfmqgbWZTa0w/MPyAykL+WctwUoeTsEHBo5+jSSoHQ+qFy6 /es/languages/javascript.min.js
sha384-qXAmSIiI587+IHpd/KU7WRz9snrtBhVCR5pST316BxhuxRbXzb6uWmB8WC/2eqUi /es/languages/markdown.js
sha384-atzUeXgldTnp0Vvir5hFSZ4MRX0FWOpxp7UdXca7uje0uL5S6swwfRhq5SB5Ag0m /es/languages/markdown.min.js
sha384-B2tWwx3GmC07EO8LzXOdP8ST25VZHxugHG+XTI4uPSvRGWHnTPKEWip5WweN7GnW /es/languages/shell.js
sha384-UO9hFSZLgfmMtuKIFmLhOz4OMlYKPDnZyxHVmn47vrmiTA6MqC2D/Y5rdVO49Alf /es/languages/shell.min.js
sha384-5DAFEjB/sJxmunBVtQT5pIOWPcB8/sbocTrB4vhqxJ3G38RVlxXiUInHwkdik75C /languages/bash.js
sha384-3LwgJG25r+ir+HS3WNVBMDCbzxie+2TxFfg/kMUMmtWF9mxd0dEDwFS2LGd8akPz /languages/bash.min.js
sha384-Qj/fL9z0ymYPbd/2AWbWGyDfM3jjtdV4Vs4KdUS6OoIbA4AahIb3PpkR8nociDdi /languages/java.js
sha384-1OHpuM8WHOF2rIMbr6F9TXndkg39R1UtQGGfiifSXWlIthYEjIVkx94n05/gy931 /languages/java.min.js
sha384-5vRFHgNazcqNV/wYjVV73vv/mmcguTGfUhutWTMzUdixVclmxoe32uu3C1i5U+b3 /languages/javascript.js
sha384-luOC72UPK+5vw8AmdAZNVaFIY8IN7MayLzqcVcnUdCCVug/rAyhze5dpWklUZW8b /languages/javascript.min.js
sha384-E5HEb58PlD3DyF1d/ePfVyiVVyWY78cCsbBBHPtlGSEFbNDHTcMoBnlt8dHP62OU /languages/markdown.js
sha384-VEGOCRct+04gpJrYhkaah46lXsjH+/u05lA+0IwU+eqzRpr2/bcRlnoHdu2xVr6+ /languages/markdown.min.js
sha384-72beB65rbLzMOcE4+YWKx5ru8/Ond638ZZwF6NlcoledcqrIWooTDsjNuAzieK1u /languages/shell.js
sha384-laOtV6vhnnfvegRPIJtGS2eVsVZ71Kh6gTxOoDhXpl91W1i6NYgtojnE+PFKWm0c /languages/shell.min.js
sha384-aZ/CcSvj6qbViX2aKaTJKcZ+ZI+8XKzhYOnfYvPeVN0xDPXEB+Ap9jIMKkEBMUam /highlight.js
sha384-xwNPEoi4nXpbQ1xr6BM7HUK7Q5DVKCT8agSw8epRjIzJw76Kxxu2w59L8F6sxYrc /highlight.min.js
```

