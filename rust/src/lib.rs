//! Snapshot codec for server-assigned block state identifiers. This is not FML.
use std::collections::{HashMap, HashSet};
use std::io::{self, Read};
const MAX_STATES: usize = 1_000_000;
const MAX_KEY_BYTES: usize = 4096;
const MAX_SNAPSHOT_BYTES: usize = 64 * 1024 * 1024;
#[derive(Debug, PartialEq, Eq)]
pub struct Registry { pub by_id: HashMap<u32,String> }
fn invalid(reason: &'static str) -> io::Error { io::Error::new(io::ErrorKind::InvalidData,reason) }
fn read_u32(r: &mut impl Read) -> io::Result<u32> { let mut b=[0;4]; r.read_exact(&mut b)?; Ok(u32::from_be_bytes(b)) }
fn read_u16(r: &mut impl Read) -> io::Result<u16> { let mut b=[0;2]; r.read_exact(&mut b)?; Ok(u16::from_be_bytes(b)) }
pub fn decode(input: &[u8]) -> io::Result<Registry> {
    if input.len()>MAX_SNAPSHOT_BYTES { return Err(invalid("snapshot too large")); }
    let mut r=io::Cursor::new(input);
    let mut magic=[0;4];r.read_exact(&mut magic)?;
    if &magic!=b"RBR1" { return Err(invalid("unsupported format")); }
    let count=read_u32(&mut r)? as usize;
    if count>MAX_STATES || count>(input.len().saturating_sub(8))/7 { return Err(invalid("invalid entry count")); }
    let mut by_id=HashMap::with_capacity(count);let mut keys=HashSet::with_capacity(count);
    for _ in 0..count {
        let id=read_u32(&mut r)?;
        let len=read_u16(&mut r)? as usize;
        if len==0 || len>MAX_KEY_BYTES { return Err(invalid("invalid key size")); }
        let mut b=vec![0;len];r.read_exact(&mut b)?;
        let s=String::from_utf8(b).map_err(|_|invalid("invalid utf8"))?;
        if !s.contains(':') || s.bytes().any(|b|b.is_ascii_control()) { return Err(invalid("invalid state name")); }
        if by_id.contains_key(&id) || !keys.insert(s.clone()) { return Err(invalid("duplicate ID or state")); }
        by_id.insert(id,s);
    }
    if r.position()!=input.len() as u64 {return Err(invalid("trailing bytes"));}
    Ok(Registry{by_id})
}
#[cfg(test)]
mod tests {
 use super::*;
 #[test] fn valid_fixture() {
  let reg=decode(include_bytes!("../../tests/synthetic.rbr")).unwrap();
  assert_eq!(reg.by_id.get(&70001).unwrap(),"example:machine[active=true,facing=north]");
  assert_eq!(reg.by_id.len(),3);
 }
 #[test] fn reject_truncated() {
  let bytes=include_bytes!("../../tests/synthetic.rbr");
  for i in 0..bytes.len() {assert!(decode(&bytes[..i]).is_err());}
 }
 #[test] fn reject_trailing() {
  let mut b=include_bytes!("../../tests/synthetic.rbr").to_vec();b.push(0);assert!(decode(&b).is_err());
 }
 #[test] fn reject_duplicate_id() {
  let mut b=b"RBR1\0\0\0\x02".to_vec();
  b.extend_from_slice(b"\0\0\0\x01\0\x03a:b");
  b.extend_from_slice(b"\0\0\0\x01\0\x03a:c");
  assert!(decode(&b).is_err());
 }
}
