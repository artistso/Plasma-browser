# Reading a loaded page

```sh
plasma-browser text URL --selector article
plasma-browser links URL --selector nav
plasma-browser metadata URL
plasma-browser extract URL --selector main --spec '{"title":"h1","urls":{"selector":"a","all":true,"attr":"href","absolute":true}}'
plasma-browser tables URL --format csv
plasma-browser markdown URL --main-only --no-images
```

See [the extraction schema](../../docs/extract.md) for field types, table
span expansion, links and metadata. Tables default to JSON. Markdown also
takes `--no-links` to keep the labels without their destinations.
`--selector` sets the root to the first match; this applies to text,
Markdown, HTML, links, metadata, tables and field extraction. Use `:scope`
in an extraction spec to read the selected root itself. URLs still resolve
against the original document base. A missing root is an error, unlike a
missing field inside the spec, which returns null or an empty array.
