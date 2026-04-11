import json
import struct

with open('flavourDB2.json') as f:
    flavordb = json.load(f)

# Step 1 - collect all unique pubchem_ids
all_molecule_ids = sorted(set(
    molecule['pubchem_id']
    for entity in flavordb
    for molecule in entity['molecules']
    if molecule['pubchem_id']
))

print(f"Total unique molecules: {len(all_molecule_ids)}")

# Step 2 - map each pubchem_id to a bit index
molecule_to_index = {mol_id: idx for idx, mol_id in enumerate(all_molecule_ids)}
vector_length = len(all_molecule_ids)

# Number of bytes needed to pack the vector as bits
byte_count = (vector_length + 7) // 8
print(f"Vector length: {vector_length} bits = {byte_count} bytes per entry")

# Step 3 - write binary file and index
# db.bin: one entry per ingredient, each entry is byte_count bytes (packed bits)
# index.txt: maps row number -> ingredient name, one per line
with open('db.bin', 'wb') as db, open('index.txt', 'w', encoding='utf-8') as idx:
    for row, entity in enumerate(flavordb):
        name = entity['entity_alias_readable']
        idx.write(f"{name}\n")

        # Build a bytearray of packed bits
        vector = bytearray(byte_count)
        for molecule in entity['molecules']:
            mol_id = molecule['pubchem_id']
            if mol_id and mol_id in molecule_to_index:
                bit_pos = molecule_to_index[mol_id]
                vector[bit_pos // 8] |= (1 << (bit_pos % 8))

        db.write(vector)

print(f"Written {len(flavordb)} entries to db.bin")
print(f"Entry size: {byte_count} bytes")
print(f"Written index to index.txt")
