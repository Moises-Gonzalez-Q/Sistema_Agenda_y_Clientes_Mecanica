const { Client } = require('pg');
const c = new Client({host:'159.112.143.28',port:5432,database:'sistema_agenda_y_clientes_mecanico',user:'dsh_agent',password:'dsh123xd',ssl:false});
(async()=>{
  await c.connect();
  const t = await c.query("select tablename from pg_tables where schemaname='public' order by 1");
  for (const r of t.rows) {
    const n = await c.query(`select count(*)::int as n from public.${r.tablename}`);
    console.log(String(n.rows[0].n).padStart(6), r.tablename);
  }
  await c.end();
})().catch(e=>{console.error('ERR',e.message);process.exit(1)});
