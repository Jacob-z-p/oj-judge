// 预热 Go 标准库构建缓存。构建参数必须与运行时编译命令一致。
// 作者：jacobzp
package main

import (
	"bufio"
	"bytes"
	"container/heap"
	"fmt"
	"math"
	"os"
	"slices"
	"sort"
	"strconv"
	"strings"
)

func main() {
	reader := bufio.NewReader(bytes.NewReader([]byte("1 2\n")))
	line, _ := reader.ReadString('\n')
	parts := strings.Fields(line)
	nums := make([]int, 0, len(parts))
	for _, part := range parts {
		n, _ := strconv.Atoi(part)
		nums = append(nums, n)
	}
	sort.Ints(nums)
	slices.Sort(nums)
	h := &intHeap{}
	heap.Init(h)
	for _, n := range nums {
		heap.Push(h, n)
	}
	sum := 0
	for h.Len() > 0 {
		sum += heap.Pop(h).(int)
	}
	fmt.Fprintln(os.Stdout, int(math.Abs(float64(sum))))
}

type intHeap []int

func (h intHeap) Len() int           { return len(h) }
func (h intHeap) Less(i, j int) bool { return h[i] < h[j] }
func (h intHeap) Swap(i, j int)      { h[i], h[j] = h[j], h[i] }
func (h *intHeap) Push(x any)        { *h = append(*h, x.(int)) }
func (h *intHeap) Pop() any {
	old := *h
	n := len(old)
	x := old[n-1]
	*h = old[:n-1]
	return x
}
