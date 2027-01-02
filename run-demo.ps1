$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    mvn -f E-CommercePlatform/pom.xml -Ph2 package
    if ($LASTEXITCODE -ne 0) { throw 'Maven build failed' }
    $h2 = "$HOME/.m2/repository/com/h2database/h2/2.4.240/h2-2.4.240.jar"
    if (!(Test-Path $h2)) { throw "Missing $h2" }
    # Adapt named defaults and CTE placement for H2 only.
    $sql=[IO.File]::ReadAllText((Resolve-Path database/neon.sql)) -replace 'NOT NULL CONSTRAINT df_\w+ DEFAULT (\S+?)(,?)(?=\s|$)','DEFAULT $1 NOT NULL$2'
    $sql=$sql -replace '(?s);(WITH SpecSeed.*?\))\s+(INSERT INTO product_specifications [^\r\n]+)',(';$2'+[Environment]::NewLine+'$1')
    [IO.File]::WriteAllText("$PWD/E-CommercePlatform/target/demo.sql",$sql)
    java "-Dloader.path=$h2" -cp E-CommercePlatform/target/E-CommercePlatform-0.0.1-SNAPSHOT.jar org.springframework.boot.loader.launch.PropertiesLauncher '--spring.datasource.url=jdbc:h2:mem:demo;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE' --spring.datasource.username=sa --spring.datasource.driver-class-name=org.h2.Driver --spring.jpa.database-platform=org.hibernate.dialect.H2Dialect --spring.sql.init.mode=always --spring.sql.init.schema-locations=file:./E-CommercePlatform/target/demo.sql --server.address=127.0.0.1 --server.port=18080
} finally {
    Pop-Location
}
