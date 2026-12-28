import tempfile,unittest,json,hashlib
from pathlib import Path
from legacy_audit import audit,valid_id
class AuditTests(unittest.TestCase):
 def test_namespaces_and_missing_refs_no_mutation(self):
  with tempfile.TemporaryDirectory() as temp:
   r=Path(temp);a=r/'local';a.mkdir();b=r/('A'*64);b.mkdir()
   (a/'shirt.garment').write_text(json.dumps({'Id':'shirt','Category':'tops'}));(a/'shirt.photo').write_bytes(b'fixture')
   (a/'outfit.look').write_text(json.dumps({'Id':'outfit','Items':[{'garment_id':'shirt'},{'garment_id':'deleted'}]}));(a/'walk.run').write_text('synthetic.mp4');(a/'walk.mp4').write_bytes(b'fixture')
   (b/'remote.run').write_text('server clip')
   def snapshot(): return {str(f.relative_to(r)):hashlib.sha256(f.read_bytes()).hexdigest() for f in r.rglob('*') if f.is_file()}
   before=snapshot();x=audit(r)
   self.assertEqual(snapshot(),before);self.assertEqual(x['issues'],[])
   self.assertEqual(next(d for d in x['datasets'] if d['kind']=='local')['missing_pieces'],1)
   self.assertEqual(next(d for d in x['datasets'] if d['kind']=='hosted')['runway'],1)
 def test_invalid_and_case_collision(self):
  with tempfile.TemporaryDirectory() as temp:
   r=Path(temp);a=r/'local';a.mkdir();(a/'bad.garment').write_text('{"Id":"../oops"}')
   (a/'A.name').write_text('x');(a/'a.name').write_text('y')
   self.assertIn('invalid garment record',audit(r)['issues'])
   # A case-insensitive filesystem cannot represent both names; Linux can.
   if len(list(a.glob('*.name')))==2:self.assertIn('case-insensitive name collision',audit(r)['issues'])
 def test_missing_original_and_clip(self):
  with tempfile.TemporaryDirectory() as temp:
   r=Path(temp);a=r/'local';a.mkdir();(a/'one.garment').write_text('{"Id":"one"}');(a/'clip.run').write_text('fixture')
   self.assertIn('missing original photo',audit(r)['issues']);self.assertIn('missing local clip',audit(r)['issues'])
 def test_bad_windows_identifiers(self):
  for v in ['../foo','a/b','a\\b','CON','COM1','a:stream','a.','']:
   self.assertFalse(valid_id(v))
  self.assertTrue(valid_id('a-b_12'))
if __name__=='__main__': unittest.main()
