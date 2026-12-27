# Exercise renderer

Run from `tools/clips3d` in PowerShell. Put `human_base_meshes_bundle.blend` (CC0, from https://www.blender.org/download/demo-files/) into `source/` first. Finished clips go to `app/src/main/assets/moves/3d-*.webp` and `moves.txt`. Use Blender 5.3 with its bundled NumPy, system Python with Pillow and NumPy, and ffmpeg / ffprobe on PATH. The source collection stays in the supplied CC0 bundle. Scratch renders and measurements live under work. Keep these for check.py or regenerate them.

```powershell
$blender = 'C:\Program Files\Blender Foundation\Blender 5.3\blender.exe'
$catalog = Get-Content -Raw -Encoding utf8 blender/catalog.json | ConvertFrom-Json
foreach ($id in $catalog.PSObject.Properties.Name) {
    & $blender -b --factory-startup --python-exit-code 1 -P blender/scene.py -- $id
    if ($LASTEXITCODE) { throw "Render failed for $id" }
    python blender/pack.py $id
    if ($LASTEXITCODE) { throw "Export failed for $id" }
    & $blender -b --factory-startup --python-exit-code 1 -P blender/scene.py -- $id audit
    if ($LASTEXITCODE) { throw "Audit failed for $id" }
}
python blender/check.py
```

Append frame numbers such as `0 15 27` after the exercise name for previews. This replaces those PNGs only. Run a complete render after editing. Audit rebuilds all 84 poses without rendering, compares them with the stored measurements and checks relative stack and cable displacement on machines.

## Adding a movement

Copy curl.py to a new Python module with a unique short name. The driver exposes geometry helpers to each module after import. One Blender unit equals one metre. Z points up, the athlete faces negative Y. Each side s is −1 or +1. The contraction q runs from 0 to 1 and back over 3.5 seconds. Set top=True to begin contracted and lower first. Set deep=True to use the sagittal thigh rotation for deep hip flexion. Set fabric to a low uniform tint weight for exercises targeting muscles under the shorts.

1. Set camera to the aim point, displacement from that point and horizontal orthographic width.
2. Return pelvis position, trunk and head pitch in degrees and a function giving ankle positions from posture(q). Flat shoes on the floor need ankle Z of 0.091. For moving contacts use shoe_angle and contact as in legpress.py. Return contact coordinates in the actual support frame with local Z zero at the support surface. Use scapula(s,q) for shoulder translation.
3. Build the station in equipment(q,P,R) with box, rod, disc and ball. Reuse unique object names each frame. See lateral.py for a moving stack.
4. Return the handle centre, elbow pole direction, unit grip axis, palm sign and actual handle object from target. Two-link IK solves the elbow and knee. The supplied upper arm and forearm-to-grip lengths are u and l. Unreachable targets stop the render.
5. Define highlight in rest coordinates with a weight from zero to one. This drives the vertex tint and a small shape correction. This function runs before helper injection.
6. Render, pack and inspect the sheet and full-size images. Pass the new name to check.py and add its title to index.html. Add the ID and title to blender/catalog.json for the default checks. They expect two hand contacts, including a support grip where applicable.

The scripts construct and pose the armature directly per sample. They do not bake a timeline or require a saved scene. The Workbench studio preset keeps renders light. The output MP4 has no audio.


## Validation

The catalog lists all 20 IDs in review order. Use the same ID for the module, work folder and output basename. Render one exercise at a time. Identical states may reuse a rendered PNG within a run. Every sample still gets posed and measured. The packer combines repeated holds and reduces WebP quality until the file is strictly below 450,000 bytes.

For normal timing inspect 0, 15 and 27. For top-first timing inspect 0, 27 and 52. Check the full sheet as well. check.py reads the saved scene measurements, tests hand error below 10 mm, support drift below 5 mm, support normal offset below 0.1 mm, raw seam equality and container settings. A separate Blender audit checks that those measurements can be reproduced.
