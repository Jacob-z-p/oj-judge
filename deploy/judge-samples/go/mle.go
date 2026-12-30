package main

import "fmt"

func main() {
	const bytes = 268 * 1024 * 1024
	buf := make([]byte, bytes)
	var sum byte
	for i := 0; i < len(buf); i += 4096 {
		buf[i] = 1
		sum += buf[i]
	}
	buf[len(buf)-1] = 1
	fmt.Println(sum, buf[0], buf[len(buf)-1])
}
