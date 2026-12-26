use std::{env,fs,io};
fn main()->io::Result<()> {
 let path=env::args_os().nth(1).ok_or_else(||io::Error::new(io::ErrorKind::InvalidInput,"usage: rustforge-registry SNAPSHOT.rbr"))?;
 if fs::metadata(&path)?.len()>64*1024*1024 {return Err(io::Error::new(io::ErrorKind::InvalidData,"snapshot too large"));}
 let reg=rustforge_registry::decode(&fs::read(path)?)?;
 println!("{} unique server state IDs",reg.by_id.len());
 let mut by_id:Vec<_>=reg.by_id.iter().collect();by_id.sort_by_key(|(n,_)|**n);
 for (id,key) in by_id.iter().take(12){println!("{id}: {key}");}
 Ok(())
}
