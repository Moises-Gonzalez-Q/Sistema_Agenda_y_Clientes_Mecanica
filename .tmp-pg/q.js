const { Client } = require('pg');
const c = new Client({host:'159.112.143.28',port:5432,database:'sistema_agenda_y_clientes_mecanico',user:'dsh_agent',password:'dsh123xd',ssl:false,connectionTimeoutMillis:15000});
(async()=>{
  await c.connect();
  const sql = process.argv[2];
  const r = await c.query(sql);
  for (const res of (Array.isArray(r)?r:[r])) {
    console.log(JSON.stringify(res.rows, null, 1));
  }
  await c.end();
})().catch(e=>{console.error('ERR', e.message); process.exit(1);});
