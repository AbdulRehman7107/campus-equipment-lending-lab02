"""Run against a local server. It creates a new set of test records on each run."""
import argparse
import json
from pathlib import Path
from urllib.error import HTTPError
from urllib.request import Request, urlopen
from uuid import uuid4

parser = argparse.ArgumentParser()
parser.add_argument("--base-url", default="http://localhost:8080")
parser.add_argument("--after-restart", action="store_true")
args = parser.parse_args()
base = args.base_url.rstrip("/") + "/api"
state_file = Path(__file__).with_name(".api-test-state.json")
passed = 0


def check(condition, message):
    global passed
    if not condition:
        raise AssertionError(message)
    passed += 1
    print("PASS:", message)


def call(method, path, expected, body=None):
    data = None if body is None else json.dumps(body).encode()
    request = Request(base + path, data=data, method=method,
                      headers={"Content-Type": "application/json"})
    try:
        with urlopen(request, timeout=15) as response:
            status, content = response.status, response.read()
    except HTTPError as exc:
        status, content = exc.code, exc.read()
    check(status == expected, f"{method} {path} -> {expected} (got {status})")
    return json.loads(content) if content else None


def dto(record, fields):
    check(set(record) == set(fields), "response contains exactly the DTO fields")


def equal(actual, expected, message):
    # JPA collections do not promise an order.
    actual, expected = actual.copy(), expected.copy()
    if "tags" in actual:
        actual["tags"] = sorted(actual["tags"])
        expected["tags"] = sorted(expected["tags"])
    check(actual == expected, message)


if args.after_restart:
    saved = json.loads(state_file.read_text())
    profile = saved["profile"]
    item = saved["item"]
    p_id, i_id = profile["id"], item["id"]
    equal(call("GET", f"/profiles/{p_id}", 200), profile, "profile survived restart")
    equal(call("GET", f"/listings/{i_id}", 200), item, "listing survived restart")
    check(any(r["id"] == i_id for r in call("GET", f"/listings/by-owner/{p_id}", 200)),
          "ownership survived restart")
    print(f"All {passed} restart checks passed.")
    raise SystemExit(0)

suffix = uuid4().hex[:10]
sample_tag = "media-" + suffix
item_tag = "camera-" + suffix
p = {"name": "Media Lab Lending Desk", "email": f"media-desk-{suffix}@example.test",
     "description": "Camera and audio equipment", "tags": ["media", sample_tag]}
profile = call("POST", "/profiles", 201, p)
pid = profile["id"]
dto(profile, ["id", "name", "email", "description", "tags"])
check(isinstance(pid, int) and pid > 0, "generated profile ID")
equal(profile, {"id": pid, **p}, "profile created from DTO")
check(any(r["id"] == pid for r in call("GET", "/profiles", 200)), "profile appears in list")
equal(call("GET", f"/profiles/{pid}", 200), profile, "profile retrieved")
check([r["id"] for r in call("GET", f"/profiles/search?tag={sample_tag.upper()}", 200)] == [pid],
      "profile mixed-case complete tag search")
check(call("GET", f"/profiles/search?tag={sample_tag[:-1]}", 200) == [], "no partial match")

other = call("POST", "/profiles", 201, {"name": "Audio Desk", "email": f"audio-{suffix}@example.test",
                                      "description": "Audio kits", "tags": ["audio"]})
oid = other["id"]
call("POST", "/profiles", 409, {**p, "email": p["email"].upper()})
call("POST", "/profiles", 400, {**p, "email": "invalid"})
call("POST", "/profiles", 400, {**p, "name": ""})
call("POST", "/profiles", 400, {**p, "tags": []})
call("GET", "/profiles/9223372036854775807", 404)

new_profile = {**p, "name": "Media Desk", "description": "Camera, audio and lighting equipment",
               "tags": ["media", sample_tag, sample_tag.upper()]}
profile = call("PUT", f"/profiles/{pid}", 200, new_profile)
equal(profile, {"id": pid, **new_profile, "tags": ["media", sample_tag]}, "PUT replaces and preserves ID; tags deduplicated")
call("PUT", f"/profiles/{pid}", 400, {"name": "Incomplete"})
call("PUT", f"/profiles/{pid}", 409, {**new_profile, "email": other["email"]})
call("PATCH", f"/profiles/{pid}", 409, {"email": other["email"].upper()})
updated = call("PATCH", f"/profiles/{pid}", 200, {"description": "Updated description"})
equal(updated, {**profile, "description": "Updated description"}, "PATCH preserves omitted fields")
profile = updated
equal(call("PATCH", f"/profiles/{pid}", 200, {"name": None, "tags": None}), profile, "explicit null is ignored")
equal(call("GET", f"/profiles/{pid}", 200), profile, "profile persisted after updates")

i = {"name": "Camera CAM-014", "description": "Mirrorless camera kit with battery and bag",
     "tags": ["camera", item_tag], "ownerId": pid}
item = call("POST", "/listings", 201, i)
iid = item["id"]
dto(item, ["id", "name", "description", "tags", "ownerId"])
check(isinstance(iid, int) and iid > 0, "generated listing ID")
equal(item, {"id": iid, **i}, "listing stores owner ID")
check(any(r["id"] == iid for r in call("GET", "/listings", 200)), "listing appears in list")
equal(call("GET", f"/listings/{iid}", 200), item, "listing retrieved")
check([r["id"] for r in call("GET", f"/listings/search?tag={item_tag.upper()}", 200)] == [iid],
      "listing mixed-case exact tag search")
check(call("GET", f"/listings/search?tag={item_tag[:-1]}", 200) == [], "listing partial tag has no match")
check([r["id"] for r in call("GET", f"/listings/by-owner/{pid}", 200)] == [iid], "owner lookup")
check(call("GET", f"/listings/by-owner/{oid}", 200) == [], "existing owner without equipment")
call("GET", "/listings/by-owner/9223372036854775807", 404)
call("POST", "/listings", 404, {**i, "ownerId": 9223372036854775807})
call("POST", "/listings", 400, {**i, "ownerId": None})
call("POST", "/listings", 400, {**i, "name": " "})
call("GET", "/listings/9223372036854775807", 404)

changed = {**i, "name": "Camera CAM-014 (kit)", "description": "Camera with accessories",
           "tags": ["camera", item_tag, item_tag.upper()], "ownerId": oid}
item = call("PUT", f"/listings/{iid}", 200, changed)
equal(item, {"id": iid, **changed, "tags": ["camera", item_tag]}, "listing PUT replaces state and preserves ID")
check(call("GET", f"/listings/by-owner/{pid}", 200) == [], "old owner has no matching listings")
check([r["id"] for r in call("GET", f"/listings/by-owner/{oid}", 200)] == [iid], "new owner relationship")
call("PUT", f"/listings/{iid}", 400, {"name": "Incomplete"})
call("PATCH", f"/listings/{iid}", 404, {"ownerId": 9223372036854775807})
call("PATCH", f"/listings/{iid}", 400, {"tags": []})
updated_item = call("PATCH", f"/listings/{iid}", 200, {"ownerId": pid})
equal(updated_item, {**item, "ownerId": pid}, "listing PATCH preserves other fields")
item = updated_item
equal(call("PATCH", f"/listings/{iid}", 200, {"description": None}), item, "null listing field ignored")
equal(call("GET", f"/listings/{iid}", 200), item, "listing persisted after updates")
call("GET", "/profiles/search?tag=", 400)
call("GET", "/listings/search?tag=", 400)

state_file.write_text(json.dumps({"profile": profile, "item": item}, indent=2))
print(f"All {passed} API checks passed. Restart the server and run again with --after-restart.")
