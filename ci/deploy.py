"""Upload a bounded artifact and invoke only the pilot's fixed SSM document."""
import hashlib
import json
import os
from pathlib import Path
import time
import uuid
import boto3
from botocore.exceptions import ClientError

BUCKET = "promotick-training-pilot-505183995217-use1"
TARGET = "i-087482b8564ca7045"
DOCUMENT = "Promotick-Training-Pilot-DEV002"
action = os.environ.get("PILOT_ACTION", "DEPLOY")
assert action in ("DEPLOY", "ROLLBACK", "STATUS")
session = boto3.Session(region_name="us-east-1")
s3 = session.client("s3")
ssm = session.client("ssm")
run_id = uuid.uuid4().hex
digest = "0" * 64
if action == "DEPLOY":
    artifact = Path("piloto.tar.gz").read_bytes()
    assert len(artifact) < 524288
    digest = hashlib.sha256(artifact).hexdigest()
    s3.put_object(Bucket=BUCKET, Key="releases/" + digest + ".tar.gz", Body=artifact,
                  ServerSideEncryption="AES256", ContentType="application/gzip")
command = ssm.send_command(DocumentName=DOCUMENT, DocumentVersion="1", InstanceIds=[TARGET],
    Parameters={"Action": [action], "ArtifactSha256": [digest], "RunId": [run_id]},
    Comment="Training pilot " + action + " Jenkins build " + os.environ["BUILD_NUMBER"], TimeoutSeconds=60)
print("Pilot operation submitted:", command["Command"]["CommandId"])
for _ in range(80):
    try:
        listed = s3.list_objects_v2(Bucket=BUCKET, Prefix='results/' + run_id + '.json', MaxKeys=1)
        if not listed.get('Contents'):
            time.sleep(3)
            continue
        result = s3.get_object(Bucket=BUCKET, Key="results/" + run_id + ".json")
        receipt = json.loads(result["Body"].read(65536))
        Path("deployment-result.json").write_text(json.dumps(receipt, indent=2) + "\n")
        print(json.dumps(receipt, indent=2))
        assert receipt["run_id"] == run_id and receipt["action"] == action
        assert receipt["success"] is True, "Pilot operation failed; inspect deployment-result.json"
        if action == "DEPLOY":
            assert receipt["artifact_sha256"] == digest
        break
    except ClientError as exc:
        if exc.response["Error"]["Code"] not in ("NoSuchKey", "404"):
            raise
        time.sleep(3)
else:
    raise TimeoutError("No deployment receipt; check the recorded SSM command before retrying")
