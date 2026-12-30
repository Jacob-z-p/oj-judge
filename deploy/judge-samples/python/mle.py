chunks = []
for _ in range(34):
    block = bytearray(8 * 1024 * 1024)
    for offset in range(0, len(block), 4096):
        block[offset] = 1
    block[-1] = 1
    chunks.append(block)
print(len(chunks))
